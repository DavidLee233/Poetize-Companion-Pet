package com.companion.server.user;

import com.companion.server.api.ApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class VerificationDeliveryQueueService {

    private static final Logger log = LoggerFactory.getLogger(VerificationDeliveryQueueService.class);
    private static final int MAX_ATTEMPTS = 3;
    private final NamedParameterJdbcTemplate jdbc;
    private final VerificationCodeDeliveryService deliveryService;

    public VerificationDeliveryQueueService(
            NamedParameterJdbcTemplate jdbc,
            VerificationCodeDeliveryService deliveryService) {
        this.jdbc = jdbc;
        this.deliveryService = deliveryService;
    }

    public void validateConfigured(String type) {
        deliveryService.validateConfigured(normalizeType(type));
    }

    public void enqueue(String type, String target, String code, String scene) {
        LocalDateTime now = LocalDateTime.now();
        jdbc.update(
                """
                insert into verification_delivery_task
                    (delivery_type, target, code, scene, status, attempts, next_attempt_at, create_time, update_time)
                values (:type, :target, :code, :scene, 'PENDING', 0, :now, :now, :now)
                """,
                new MapSqlParameterSource()
                        .addValue("type", normalizeType(type))
                        .addValue("target", target)
                        .addValue("code", code)
                        .addValue("scene", scene)
                        .addValue("now", now));
    }

    public void enqueueTest(String type, String target) {
        String normalizedType = normalizeType(type);
        String normalizedTarget = normalizeTarget(normalizedType, target);
        deliveryService.validateConfigured(normalizedType);
        if ("SMS".equals(normalizedType)) {
            deliveryService.deliver(normalizedType, normalizedTarget, "123456", "CONFIG_TEST");
            return;
        }
        enqueue(normalizedType, normalizedTarget, "123456", "CONFIG_TEST");
    }

    @Scheduled(fixedDelayString = "${app.verification.queue-delay-ms:500}")
    public void deliverPending() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime stuckBefore = now.minusMinutes(5);
        List<Map<String, Object>> tasks = jdbc.queryForList(
                """
                select id, delivery_type, target, code, scene, attempts
                from verification_delivery_task
                where ((status in ('PENDING','RETRY') and next_attempt_at <= :now)
                    or (status = 'SENDING' and update_time < :stuckBefore))
                order by id limit 10
                """,
                new MapSqlParameterSource().addValue("now", now).addValue("stuckBefore", stuckBefore));
        for (Map<String, Object> task : tasks) {
            deliverOne(task, now, stuckBefore);
        }
    }

    private void deliverOne(Map<String, Object> task, LocalDateTime now, LocalDateTime stuckBefore) {
        long id = ((Number) task.get("id")).longValue();
        int previousAttempts = ((Number) task.get("attempts")).intValue();
        int claimed = jdbc.update(
                """
                update verification_delivery_task
                set status='SENDING', attempts=attempts+1, update_time=:now
                where id=:id and ((status in ('PENDING','RETRY') and next_attempt_at <= :now)
                    or (status='SENDING' and update_time < :stuckBefore))
                """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("now", now)
                        .addValue("stuckBefore", stuckBefore));
        if (claimed != 1) return;

        try {
            deliveryService.deliver(
                    String.valueOf(task.get("delivery_type")),
                    String.valueOf(task.get("target")),
                    String.valueOf(task.get("code")),
                    String.valueOf(task.get("scene")));
            jdbc.update(
                    "update verification_delivery_task set status='SENT', last_error=null, update_time=:now where id=:id",
                    new MapSqlParameterSource().addValue("id", id).addValue("now", LocalDateTime.now()));
        } catch (RuntimeException exception) {
            int attempts = previousAttempts + 1;
            boolean failed = attempts >= MAX_ATTEMPTS;
            LocalDateTime nextAttempt = LocalDateTime.now().plusSeconds(10L * attempts);
            jdbc.update(
                    """
                    update verification_delivery_task
                    set status=:status, last_error=:error, next_attempt_at=:nextAttempt, update_time=:now
                    where id=:id
                    """,
                    new MapSqlParameterSource()
                            .addValue("id", id)
                            .addValue("status", failed ? "FAILED" : "RETRY")
                            .addValue("error", abbreviate(rootMessage(exception), 500))
                            .addValue("nextAttempt", nextAttempt)
                            .addValue("now", LocalDateTime.now()));
            log.warn("verification delivery {}. taskId={}, attempt={}",
                    failed ? "failed" : "will retry", id, attempts);
        }
    }

    @Scheduled(cron = "0 20 3 * * *")
    public void cleanOldTasks() {
        jdbc.update(
                "delete from verification_delivery_task where status='SENT' and update_time < :cutoff",
                Map.of("cutoff", LocalDateTime.now().minusDays(1)));
        jdbc.update(
                "delete from verification_delivery_task where status='FAILED' and update_time < :cutoff",
                Map.of("cutoff", LocalDateTime.now().minusDays(7)));
    }

    private String normalizeType(String type) {
        String normalized = type == null ? "" : type.trim().toUpperCase(Locale.ROOT);
        if (!"EMAIL".equals(normalized) && !"SMS".equals(normalized)) {
            throw new ApiException("验证码类型仅支持 EMAIL 或 SMS");
        }
        return normalized;
    }

    private String normalizeTarget(String type, String target) {
        if (!StringUtils.hasText(target)) throw new ApiException("请填写测试接收地址");
        String normalized = target.trim();
        if ("EMAIL".equals(type)
                && !normalized.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new ApiException("测试邮箱格式不正确");
        }
        if ("SMS".equals(type) && !normalized.matches("^1[3-9]\\d{9}$")) {
            throw new ApiException("测试手机号格式不正确");
        }
        return "EMAIL".equals(type) ? normalized.toLowerCase(Locale.ROOT) : normalized;
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getClass().getSimpleName() + ": " + current.getMessage();
    }

    private String abbreviate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) return value;
        return value.substring(0, maxLength);
    }
}
