package com.companion.server.oauth;

import com.companion.server.api.ApiException;
import com.companion.server.config.SecretValueService;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class OAuthProviderConfigService {
    private final NamedParameterJdbcTemplate jdbc;
    private final SecretValueService secrets;
    private final String publicBaseUrl;

    public OAuthProviderConfigService(
            NamedParameterJdbcTemplate jdbc,
            SecretValueService secrets,
            @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.jdbc = jdbc;
        this.secrets = secrets;
        this.publicBaseUrl = stripTrailingSlash(publicBaseUrl);
    }

    public List<OAuthProviderView> views() {
        ensureRows();
        return Arrays.stream(OAuthProvider.values()).map(this::view).toList();
    }

    public OAuthProviderConfig required(OAuthProvider provider) {
        Map<String, Object> row = row(provider);
        boolean enabled = bool(row.get("enabled"));
        String clientId = text(row.get("client_id"));
        String clientSecret = secrets.decrypt(text(row.get("client_secret_cipher")));
        if (!enabled || !StringUtils.hasText(clientId) || !StringUtils.hasText(clientSecret)) {
            throw new ApiException(provider.displayName() + " 登录尚未配置或启用");
        }
        return new OAuthProviderConfig(provider, true, clientId, clientSecret);
    }

    public OAuthProviderView update(OAuthProvider provider, UpdateOAuthProviderRequest request) {
        Map<String, Object> old = row(provider);
        String clientId = trim(request.clientId());
        String secretCipher = text(old.get("client_secret_cipher"));
        if (request.clearClientSecret()) secretCipher = null;
        else if (StringUtils.hasText(request.clientSecret())) secretCipher = secrets.encrypt(request.clientSecret().trim());
        if (request.enabled() && (!StringUtils.hasText(clientId) || !StringUtils.hasText(secretCipher))) {
            throw new ApiException("启用 " + provider.displayName() + " 登录前请填写 Client ID 和 Client Secret");
        }
        jdbc.update("update oauth_provider_config set enabled=:enabled,client_id=:clientId,client_secret_cipher=:secret,update_time=:now where provider=:provider",
                new MapSqlParameterSource().addValue("enabled", request.enabled()).addValue("clientId", clientId)
                        .addValue("secret", secretCipher).addValue("now", LocalDateTime.now()).addValue("provider", provider.name()));
        return view(provider);
    }

    public List<OAuthProviderView> enabledViews() {
        return views().stream().filter(OAuthProviderView::enabled).toList();
    }

    public String callbackUrl(OAuthProvider provider) {
        return publicBaseUrl + "/api/app/auth/oauth/" + provider.name().toLowerCase().replace('_', '-') + "/callback";
    }

    private OAuthProviderView view(OAuthProvider provider) {
        Map<String, Object> row = row(provider);
        Object time = row.get("update_time");
        LocalDateTime updated = time instanceof Timestamp timestamp ? timestamp.toLocalDateTime()
                : time instanceof LocalDateTime localDateTime ? localDateTime : null;
        return new OAuthProviderView(provider.name(), provider.displayName(), bool(row.get("enabled")),
                text(row.get("client_id")), StringUtils.hasText(text(row.get("client_secret_cipher"))), callbackUrl(provider), updated);
    }

    private Map<String, Object> row(OAuthProvider provider) {
        ensureRow(provider);
        return jdbc.queryForMap("select * from oauth_provider_config where provider=:provider", Map.of("provider", provider.name()));
    }

    private void ensureRows() { Arrays.stream(OAuthProvider.values()).forEach(this::ensureRow); }
    private void ensureRow(OAuthProvider provider) {
        jdbc.update("insert into oauth_provider_config(provider,enabled,create_time,update_time) select :provider,false,:now,:now where not exists (select 1 from oauth_provider_config where provider=:provider)",
                new MapSqlParameterSource().addValue("provider", provider.name()).addValue("now", LocalDateTime.now()));
    }
    private static boolean bool(Object value) { return Boolean.TRUE.equals(value) || value instanceof Number number && number.intValue() != 0; }
    private static String text(Object value) { return value == null ? "" : String.valueOf(value); }
    private static String trim(String value) { return value == null ? "" : value.trim(); }
    private static String stripTrailingSlash(String value) { return value != null && value.endsWith("/") ? value.substring(0, value.length() - 1) : value; }
}
