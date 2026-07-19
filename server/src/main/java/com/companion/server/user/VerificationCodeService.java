package com.companion.server.user;

import com.companion.server.api.ApiException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class VerificationCodeService {

    private static final Logger log = LoggerFactory.getLogger(VerificationCodeService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Map<String, String> COMMON_EMAIL_DOMAIN_FIXES = Map.ofEntries(
            Map.entry("gamil.com", "gmail.com"),
            Map.entry("gmial.com", "gmail.com"),
            Map.entry("gmai.com", "gmail.com"),
            Map.entry("gmail.con", "gmail.com"),
            Map.entry("outlok.com", "outlook.com"),
            Map.entry("outllok.com", "outlook.com"),
            Map.entry("outlook.con", "outlook.com"),
            Map.entry("hotmial.com", "hotmail.com"),
            Map.entry("hotmal.com", "hotmail.com"),
            Map.entry("qq.con", "qq.com"),
            Map.entry("163.con", "163.com"));

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final VerificationDeliveryQueueService deliveryQueueService;
    private final ConcurrentMap<String, ReentrantLock> sendLocks = new ConcurrentHashMap<>();

    public VerificationCodeService(
            NamedParameterJdbcTemplate jdbcTemplate,
            VerificationDeliveryQueueService deliveryQueueService) {
        this.jdbcTemplate = jdbcTemplate;
        this.deliveryQueueService = deliveryQueueService;
    }

    @Transactional
    public CodeDeliveryResult sendCode(SendCodeRequest request) {
        String type = normalizeType(request.type());
        String scene = normalizeScene(request.scene());
        String place = normalizePlace(request.place(), type);
        String lockKey = type + ":" + scene + ":" + place;
        ReentrantLock lock = sendLocks.computeIfAbsent(lockKey, key -> new ReentrantLock());
        lock.lock();
        try {
            return doSendCode(type, scene, place);
        } finally {
            lock.unlock();
            if (!lock.hasQueuedThreads()) {
                sendLocks.remove(lockKey, lock);
            }
        }
    }

    private CodeDeliveryResult doSendCode(String type, String scene, String place) {
        LocalDateTime now = LocalDateTime.now();
        Integer recentCount = jdbcTemplate.queryForObject(
                """
                select count(1) from verification_code
                where place = :place and scene = :scene and create_time > :since
                """,
                new MapSqlParameterSource()
                        .addValue("place", place)
                        .addValue("scene", scene)
                        .addValue("since", now.minusMinutes(1)),
                Integer.class);
        if (recentCount != null && recentCount > 0) {
            throw new ApiException("验证码发送过于频繁，请 60 秒后再试");
        }

        String code = String.valueOf(100000 + RANDOM.nextInt(900000));
        deliveryQueueService.validateConfigured(type);
        LocalDateTime expiresAt = now.plusMinutes(5);
        jdbcTemplate.update(
                """
                insert into verification_code (place, code_type, scene, code, used, expires_at, create_time)
                values (:place, :codeType, :scene, :code, false, :expiresAt, :createTime)
                """,
                new MapSqlParameterSource()
                        .addValue("place", place)
                        .addValue("codeType", type)
                        .addValue("scene", scene)
                        .addValue("code", code)
                        .addValue("expiresAt", expiresAt)
                        .addValue("createTime", now));
        deliveryQueueService.enqueue(type, place, code, scene);
        log.info("verification code queued. type={}, scene={}, place={}", type, scene, maskPlace(place, type));
        return new CodeDeliveryResult(scene, type, place, 300);
    }

    public void verifyCode(String place, String scene, String code) {
        String normalizedScene = normalizeScene(scene);
        String normalizedPlace = normalizePlaceForLookup(place);
        Long rowId = jdbcTemplate.query(
                        """
                        select id from verification_code
                        where place = :place and scene = :scene and code = :code
                          and used = false and expires_at > :now
                        order by id desc limit 1
                        """,
                        new MapSqlParameterSource()
                                .addValue("place", normalizedPlace)
                                .addValue("scene", normalizedScene)
                                .addValue("code", code == null ? "" : code.trim())
                                .addValue("now", LocalDateTime.now()),
                        (rs, rowNum) -> rs.getLong("id"))
                .stream()
                .findFirst()
                .orElse(null);
        if (rowId == null) {
            throw new ApiException("验证码错误或已过期");
        }
        jdbcTemplate.update("update verification_code set used = true where id = :id", new MapSqlParameterSource("id", rowId));
    }

    private String normalizeType(String type) {
        String normalized = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        if (!"EMAIL".equals(normalized) && !"SMS".equals(normalized)) {
            throw new ApiException("验证码类型仅支持 EMAIL 或 SMS");
        }
        return normalized;
    }

    private String maskPlace(String place, String type) {
        if ("EMAIL".equals(type)) {
            int separator = place.indexOf('@');
            return separator > 1 ? place.charAt(0) + "***" + place.substring(separator) : "***";
        }
        return place.length() >= 7 ? place.substring(0, 3) + "****" + place.substring(place.length() - 4) : "***";
    }

    private String normalizeScene(String scene) {
        String normalized = scene == null ? "" : scene.trim().toUpperCase(Locale.ROOT);
        if (!"REGISTER".equals(normalized) && !"LOGIN".equals(normalized) && !"RESET_PASSWORD".equals(normalized)) {
            throw new ApiException("验证码场景不支持");
        }
        return normalized;
    }

    private String normalizePlace(String place, String type) {
        String normalized = normalizePlaceForLookup(place);
        if ("EMAIL".equals(type)) {
            if (!normalized.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
                throw new ApiException("邮箱格式不正确");
            }
            String suggestion = getSuggestedEmail(normalized);
            if (StringUtils.hasText(suggestion)) {
                throw new ApiException("邮箱域名可能写错了，你是不是想输入 " + suggestion + "？");
            }
        }
        if ("SMS".equals(type) && !normalized.matches("^1[3-9]\\d{9}$")) {
            throw new ApiException("手机号格式不正确");
        }
        return normalized;
    }

    private String normalizePlaceForLookup(String place) {
        if (!StringUtils.hasText(place)) {
            throw new ApiException("发送目标不能为空");
        }
        String normalized = place.trim();
        return normalized.contains("@") ? normalized.toLowerCase(Locale.ROOT) : normalized;
    }

    private String getSuggestedEmail(String email) {
        int separatorIndex = email.lastIndexOf('@');
        if (separatorIndex <= 0) {
            return "";
        }
        String localPart = email.substring(0, separatorIndex);
        String domain = email.substring(separatorIndex + 1);
        String correctedDomain = COMMON_EMAIL_DOMAIN_FIXES.get(domain);
        return correctedDomain == null ? "" : localPart + "@" + correctedDomain;
    }
}
