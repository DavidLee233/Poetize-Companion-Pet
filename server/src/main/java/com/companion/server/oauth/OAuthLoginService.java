package com.companion.server.oauth;

import com.companion.server.api.ApiException;
import com.companion.server.user.UserAuthView;
import com.companion.server.user.UserEntity;
import com.companion.server.user.UserProfile;
import com.companion.server.user.UserRepository;
import com.companion.server.user.UserSessionService;
import com.companion.server.user.VerificationCodeService;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class OAuthLoginService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final NamedParameterJdbcTemplate jdbc;
    private final OAuthProviderConfigService configService;
    private final OAuthRemoteClient remoteClient;
    private final UserRepository userRepository;
    private final UserSessionService sessionService;
    private final VerificationCodeService verificationCodeService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public OAuthLoginService(NamedParameterJdbcTemplate jdbc, OAuthProviderConfigService configService,
            OAuthRemoteClient remoteClient, UserRepository userRepository, UserSessionService sessionService,
            VerificationCodeService verificationCodeService) {
        this.jdbc = jdbc;
        this.configService = configService;
        this.remoteClient = remoteClient;
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.verificationCodeService = verificationCodeService;
    }

    public OAuthStartView start(OAuthProvider provider) {
        OAuthProviderConfig config = configService.required(provider);
        cleanupExpired();
        byte[] stateBytes = new byte[32];
        RANDOM.nextBytes(stateBytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(stateBytes);
        LocalDateTime now = LocalDateTime.now();
        jdbc.update("insert into oauth_login_state(state_hash,provider,status,expires_at,create_time,update_time) values(:hash,:provider,'PENDING',:expires,:now,:now)",
                new MapSqlParameterSource().addValue("hash", hash(state)).addValue("provider", provider.name())
                        .addValue("expires", now.plusMinutes(10)).addValue("now", now));
        StringBuilder url = new StringBuilder(provider.authorizeUrl())
                .append("?response_type=code&client_id=").append(encode(config.clientId()))
                .append("&redirect_uri=").append(encode(configService.callbackUrl(provider)))
                .append("&state=").append(encode(state));
        if (StringUtils.hasText(provider.scope())) url.append("&scope=").append(encode(provider.scope()));
        if (provider == OAuthProvider.GOOGLE) url.append("&prompt=select_account");
        return new OAuthStartView(provider.name(), state, url.toString());
    }

    public void callback(OAuthProvider provider, String code, String state, String remoteError) {
        if (!StringUtils.hasText(state)) throw new ApiException("第三方登录状态参数缺失");
        Map<String, Object> row = stateRow(state);
        if (!provider.name().equals(text(row.get("provider")))) throw new ApiException("第三方登录平台不匹配");
        if (expired(row)) throw new ApiException("第三方登录已超时，请重新发起");
        if (!"PENDING".equals(text(row.get("status")))) return;
        if (StringUtils.hasText(remoteError)) {
            fail(state, "授权已取消或被平台拒绝");
            return;
        }
        if (!StringUtils.hasText(code)) {
            fail(state, "第三方平台未返回授权码");
            return;
        }
        int claimed = jdbc.update("update oauth_login_state set status='EXCHANGING',update_time=:now where state_hash=:hash and status='PENDING'",
                new MapSqlParameterSource().addValue("hash", hash(state)).addValue("now", LocalDateTime.now()));
        if (claimed == 0) return;
        try {
            OAuthRemoteProfile profile = remoteClient.exchange(configService.required(provider), code, configService.callbackUrl(provider));
            completeRemoteIdentity(provider, state, profile);
        } catch (RuntimeException exception) {
            fail(state, exception.getMessage());
        }
    }

    @Transactional
    protected void completeRemoteIdentity(OAuthProvider provider, String state, OAuthRemoteProfile profile) {
        Long linkedUserId = jdbc.query("select user_id from user_oauth_identity where provider=:provider and provider_user_id=:externalId",
                new MapSqlParameterSource().addValue("provider", provider.name()).addValue("externalId", profile.userId()),
                (rs, rowNum) -> rs.getLong("user_id")).stream().findFirst().orElse(null);
        LocalDateTime now = LocalDateTime.now();
        MapSqlParameterSource values = new MapSqlParameterSource().addValue("hash", hash(state))
                .addValue("externalId", profile.userId()).addValue("username", profile.username())
                .addValue("email", emptyToNull(profile.email())).addValue("avatar", emptyToNull(profile.avatar())).addValue("now", now);
        if (linkedUserId != null) {
            UserEntity user = enabledUser(linkedUserId);
            String token = sessionService.createSession(linkedUserId);
            values.addValue("userId", linkedUserId).addValue("token", token);
            jdbc.update("update oauth_login_state set status='AUTHENTICATED',provider_user_id=:externalId,provider_username=:username,provider_email=:email,provider_avatar=:avatar,user_id=:userId,app_access_token=:token,update_time=:now where state_hash=:hash", values);
            jdbc.update("update user_oauth_identity set provider_username=:username,provider_email=:email,provider_avatar=:avatar,update_time=:now where provider=:provider and provider_user_id=:externalId",
                    values.addValue("provider", provider.name()));
            return;
        }
        jdbc.update("update oauth_login_state set status='NEEDS_BINDING',provider_user_id=:externalId,provider_username=:username,provider_email=:email,provider_avatar=:avatar,update_time=:now where state_hash=:hash", values);
    }

    public OAuthResultView result(String state) {
        Map<String, Object> row = stateRow(state);
        OAuthProvider provider = OAuthProvider.parse(text(row.get("provider")));
        if (expired(row)) return result("FAILED", provider, row, "授权状态已过期，请重新尝试", null);
        String status = text(row.get("status"));
        if ("EXCHANGING".equals(status)) status = "PENDING";
        if ("AUTHENTICATED".equals(status)) {
            Long userId = number(row.get("user_id"));
            UserProfile profile = enabledUser(userId).toProfile();
            return result(status, provider, row, "登录成功", new UserAuthView(profile, text(row.get("app_access_token"))));
        }
        return result(status, provider, row, "FAILED".equals(status) ? text(row.get("error_message")) : "", null);
    }

    @Transactional
    public UserAuthView completeRegistration(OAuthCompleteRegistrationRequest request) {
        Map<String, Object> row = jdbc.query("select * from oauth_login_state where state_hash=:hash for update",
                Map.of("hash", hash(request.state())), (rs, rowNum) -> {
                    java.util.HashMap<String, Object> values = new java.util.HashMap<>();
                    java.sql.ResultSetMetaData metadata = rs.getMetaData();
                    for (int i = 1; i <= metadata.getColumnCount(); i++) values.put(metadata.getColumnLabel(i).toLowerCase(Locale.ROOT), rs.getObject(i));
                    return values;
                }).stream().findFirst().orElseThrow(() -> new ApiException("第三方注册状态无效，请重新授权"));
        if (expired(row) || !"NEEDS_BINDING".equals(text(row.get("status")))) throw new ApiException("第三方注册状态无效或已使用");
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String phone = request.phoneNumber().trim();
        if (userRepository.existsByEmail(email)) throw new ApiException("该邮箱已绑定其他账号，请更换邮箱或直接使用邮箱登录");
        if (userRepository.existsByPhone(phone)) throw new ApiException("该手机号已绑定其他账号，请更换手机号或直接使用手机号登录");
        verificationCodeService.verifyCode(email, "REGISTER", request.emailCode());
        verificationCodeService.verifyCode(phone, "REGISTER", request.phoneCode());
        OAuthProvider provider = OAuthProvider.parse(text(row.get("provider")));
        String username = availableUsername(text(row.get("provider_username")), provider);
        String avatar = text(row.get("provider_avatar"));
        if (!StringUtils.hasText(avatar)) avatar = "/avatars/default-1.svg";
        try {
            Long userId = userRepository.insert(username, passwordEncoder.encode(UUID.randomUUID().toString()), email, phone, avatar);
            LocalDateTime now = LocalDateTime.now();
            jdbc.update("insert into user_oauth_identity(user_id,provider,provider_user_id,provider_username,provider_email,provider_avatar,create_time,update_time) values(:userId,:provider,:externalId,:providerUsername,:providerEmail,:avatar,:now,:now)",
                    new MapSqlParameterSource().addValue("userId", userId).addValue("provider", provider.name())
                            .addValue("externalId", text(row.get("provider_user_id"))).addValue("providerUsername", text(row.get("provider_username")))
                            .addValue("providerEmail", emptyToNull(text(row.get("provider_email"))))
                            .addValue("avatar", emptyToNull(text(row.get("provider_avatar"))))
                            .addValue("now", now));
            String token = sessionService.createSession(userId);
            jdbc.update("update oauth_login_state set status='AUTHENTICATED',user_id=:userId,app_access_token=:token,update_time=:now where state_hash=:hash",
                    new MapSqlParameterSource().addValue("userId", userId).addValue("token", token).addValue("now", now).addValue("hash", hash(request.state())));
            return new UserAuthView(userRepository.findById(userId).orElseThrow().toProfile(), token);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException("该第三方账号、邮箱或手机号已被绑定，请重新登录");
        }
    }

    private UserEntity enabledUser(Long userId) {
        UserEntity user = userRepository.findById(userId).orElseThrow(() -> new ApiException("关联的本地账号不存在"));
        if (!Boolean.TRUE.equals(user.userStatus())) throw new ApiException("关联账号已被禁用");
        return user;
    }
    private String availableUsername(String remoteUsername, OAuthProvider provider) {
        String base = remoteUsername == null ? "" : remoteUsername.trim().replaceAll("\\s+", "_").replaceAll("[^\\p{L}\\p{N}_-]", "");
        if (base.length() > 32) base = base.substring(0, 32);
        if (base.length() < 2 || base.matches("\\d{11}") || base.contains("@")) base = provider.name().toLowerCase(Locale.ROOT) + "_user";
        if (!userRepository.existsByUsername(base)) return base;
        String suffixBase = base.substring(0, Math.min(base.length(), 23)) + "_" + provider.name().toLowerCase(Locale.ROOT).replace("_", "");
        String candidate = suffixBase;
        int number = 2;
        while (userRepository.existsByUsername(candidate)) candidate = suffixBase.substring(0, Math.min(suffixBase.length(), 28)) + number++;
        return candidate;
    }
    private OAuthResultView result(String status, OAuthProvider provider, Map<String, Object> row, String message, UserAuthView auth) {
        return new OAuthResultView(status, provider.name(), provider.displayName(), availableUsername(text(row.get("provider_username")), provider),
                text(row.get("provider_email")), text(row.get("provider_avatar")), message, auth);
    }
    private Map<String, Object> stateRow(String state) {
        if (!StringUtils.hasText(state) || state.length() < 32 || state.length() > 128) throw new ApiException("第三方登录状态参数无效");
        return jdbc.queryForList("select * from oauth_login_state where state_hash=:hash", Map.of("hash", hash(state)))
                .stream().findFirst().orElseThrow(() -> new ApiException("第三方登录状态无效，请重新发起授权"));
    }
    private boolean expired(Map<String, Object> row) {
        Object value = row.get("expires_at");
        LocalDateTime expires = value instanceof java.sql.Timestamp timestamp ? timestamp.toLocalDateTime() : (LocalDateTime) value;
        return expires == null || expires.isBefore(LocalDateTime.now());
    }
    private void fail(String state, String message) {
        jdbc.update("update oauth_login_state set status='FAILED',error_message=:message,update_time=:now where state_hash=:hash",
                new MapSqlParameterSource().addValue("message", StringUtils.hasText(message) ? message : "第三方登录失败")
                        .addValue("now", LocalDateTime.now()).addValue("hash", hash(state)));
    }
    private void cleanupExpired() { jdbc.update("delete from oauth_login_state where expires_at < :before", Map.of("before", LocalDateTime.now().minusHours(1))); }
    private static String hash(String state) { try { return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(state.getBytes(StandardCharsets.UTF_8))); } catch (Exception e) { throw new IllegalStateException(e); } }
    private static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private static Long number(Object value) { return value instanceof Number number ? number.longValue() : null; }
    private static String emptyToNull(String value) { return StringUtils.hasText(value) ? value : null; }
}
