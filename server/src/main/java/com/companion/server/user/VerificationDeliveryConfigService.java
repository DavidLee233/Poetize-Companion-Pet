package com.companion.server.user;

import com.companion.server.api.ApiException;
import com.companion.server.config.SecretValueService;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class VerificationDeliveryConfigService {
    private final NamedParameterJdbcTemplate jdbc;
    private final SecretValueService secrets;

    public VerificationDeliveryConfigService(NamedParameterJdbcTemplate jdbc, SecretValueService secrets) {
        this.jdbc = jdbc;
        this.secrets = secrets;
    }

    public VerificationDeliveryConfig current() {
        Map<String, Object> row = row();
        return new VerificationDeliveryConfig(
                bool(row, "email_enabled"), text(row, "smtp_host"), number(row, "smtp_port", 465),
                text(row, "smtp_username"), secrets.decrypt(text(row, "smtp_password_cipher")),
                text(row, "email_from"), bool(row, "smtp_auth"), bool(row, "smtp_ssl_enabled"),
                bool(row, "smtp_starttls_enabled"), bool(row, "smtp_starttls_required"),
                bool(row, "sms_enabled"), provider(text(row, "sms_provider")),
                text(row, "sms_webhook_url"), secrets.decrypt(text(row, "sms_webhook_token_cipher")),
                text(row, "aliyun_access_key_id"),
                secrets.decrypt(text(row, "aliyun_access_key_secret_cipher")),
                text(row, "aliyun_sign_name"), text(row, "aliyun_template_code"));
    }

    public VerificationDeliveryConfigView view() {
        Map<String, Object> row = row();
        return new VerificationDeliveryConfigView(
                bool(row, "email_enabled"), text(row, "smtp_host"), number(row, "smtp_port", 465),
                text(row, "smtp_username"), StringUtils.hasText(text(row, "smtp_password_cipher")),
                text(row, "email_from"), bool(row, "smtp_auth"), bool(row, "smtp_ssl_enabled"),
                bool(row, "smtp_starttls_enabled"), bool(row, "smtp_starttls_required"),
                bool(row, "sms_enabled"), provider(text(row, "sms_provider")),
                text(row, "sms_webhook_url"), StringUtils.hasText(text(row, "sms_webhook_token_cipher")),
                text(row, "aliyun_access_key_id"),
                StringUtils.hasText(text(row, "aliyun_access_key_secret_cipher")),
                text(row, "aliyun_sign_name"), text(row, "aliyun_template_code"),
                time(row.get("update_time")));
    }

    public VerificationDeliveryConfigView update(UpdateVerificationDeliveryConfigRequest request) {
        String host = trim(request.smtpHost());
        String username = trim(request.smtpUsername());
        String from = trim(request.emailFrom());
        String smsProvider = provider(request.smsProvider());
        String smsUrl = trim(request.smsWebhookUrl());
        String aliyunKeyId = trim(request.aliyunAccessKeyId());
        String aliyunSignName = trim(request.aliyunSignName());
        String aliyunTemplateCode = trim(request.aliyunTemplateCode());

        if (request.emailEnabled()
                && (!StringUtils.hasText(host) || !StringUtils.hasText(username) || !StringUtils.hasText(from))) {
            throw new ApiException("启用邮箱验证码前请完整填写 SMTP 主机、账号和发件地址");
        }
        if (request.smsEnabled() && "WEBHOOK".equals(smsProvider) && !StringUtils.hasText(smsUrl)) {
            throw new ApiException("启用通用 Webhook 短信前请填写 Webhook 地址");
        }
        if (request.smsEnabled() && "ALIYUN_PNVS".equals(smsProvider)
                && (!StringUtils.hasText(aliyunKeyId)
                    || !StringUtils.hasText(aliyunSignName)
                    || !StringUtils.hasText(aliyunTemplateCode))) {
            throw new ApiException("启用阿里云 PNVS 前请完整填写 AccessKey ID、系统签名和模板 CODE");
        }

        Map<String, Object> old = row();
        String passwordCipher = secretUpdate(text(old, "smtp_password_cipher"),
                request.smtpPassword(), request.clearSmtpPassword());
        String tokenCipher = secretUpdate(text(old, "sms_webhook_token_cipher"),
                request.smsWebhookToken(), request.clearSmsWebhookToken());
        String aliyunSecretCipher = secretUpdate(text(old, "aliyun_access_key_secret_cipher"),
                request.aliyunAccessKeySecret(), request.clearAliyunAccessKeySecret());

        if (request.emailEnabled() && !StringUtils.hasText(passwordCipher)) {
            throw new ApiException("启用邮箱验证码前请填写 SMTP 授权码或应用密码");
        }
        if (request.smsEnabled() && "ALIYUN_PNVS".equals(smsProvider)
                && !StringUtils.hasText(aliyunSecretCipher)) {
            throw new ApiException("启用阿里云 PNVS 前请填写 AccessKey Secret");
        }

        jdbc.update(
                """
                update verification_delivery_config set
                  email_enabled=:emailEnabled,smtp_host=:host,smtp_port=:port,
                  smtp_username=:username,smtp_password_cipher=:password,email_from=:emailFrom,
                  smtp_auth=:auth,smtp_ssl_enabled=:ssl,smtp_starttls_enabled=:starttls,
                  smtp_starttls_required=:starttlsRequired,sms_enabled=:smsEnabled,
                  sms_provider=:smsProvider,sms_webhook_url=:smsUrl,
                  sms_webhook_token_cipher=:smsToken,aliyun_access_key_id=:aliyunKeyId,
                  aliyun_access_key_secret_cipher=:aliyunSecret,aliyun_sign_name=:aliyunSignName,
                  aliyun_template_code=:aliyunTemplateCode,update_time=:now where id=1
                """,
                new MapSqlParameterSource()
                        .addValue("emailEnabled", request.emailEnabled()).addValue("host", host)
                        .addValue("port", request.smtpPort()).addValue("username", username)
                        .addValue("password", passwordCipher).addValue("emailFrom", from)
                        .addValue("auth", request.smtpAuth()).addValue("ssl", request.smtpSslEnabled())
                        .addValue("starttls", request.smtpStarttlsEnabled())
                        .addValue("starttlsRequired", request.smtpStarttlsRequired())
                        .addValue("smsEnabled", request.smsEnabled()).addValue("smsProvider", smsProvider)
                        .addValue("smsUrl", smsUrl).addValue("smsToken", tokenCipher)
                        .addValue("aliyunKeyId", aliyunKeyId).addValue("aliyunSecret", aliyunSecretCipher)
                        .addValue("aliyunSignName", aliyunSignName)
                        .addValue("aliyunTemplateCode", aliyunTemplateCode)
                        .addValue("now", LocalDateTime.now()));
        return view();
    }

    private Map<String, Object> row() {
        jdbc.update("insert into verification_delivery_config(id) select 1 where not exists "
                + "(select 1 from verification_delivery_config where id=1)", Map.of());
        return jdbc.queryForMap("select * from verification_delivery_config where id=1", Map.of());
    }

    private String secretUpdate(String old, String value, boolean clear) {
        if (clear) return null;
        if (value != null && !value.isBlank()) return secrets.encrypt(value.trim());
        return old;
    }

    private static String provider(String value) {
        String normalized = trim(value).toUpperCase(Locale.ROOT);
        if (!"ALIYUN_PNVS".equals(normalized) && !"WEBHOOK".equals(normalized)) return "WEBHOOK";
        return normalized;
    }

    private static String trim(String value) { return value == null ? "" : value.trim(); }
    private static String text(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? "" : String.valueOf(value);
    }
    private static boolean bool(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return Boolean.TRUE.equals(value) || (value instanceof Number n && n.intValue() != 0);
    }
    private static int number(Map<String, Object> row, String key, int fallback) {
        Object value = row.get(key);
        return value instanceof Number n ? n.intValue() : fallback;
    }
    private static LocalDateTime time(Object value) {
        return value instanceof Timestamp t ? t.toLocalDateTime()
                : value instanceof LocalDateTime t ? t : null;
    }
}
