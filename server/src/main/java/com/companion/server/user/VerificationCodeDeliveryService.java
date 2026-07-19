package com.companion.server.user;

import com.companion.server.api.ApiException;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeRequest;
import com.aliyun.dypnsapi20170525.models.SendSmsVerifyCodeResponse;
import com.aliyun.teaopenapi.models.Config;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class VerificationCodeDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(VerificationCodeDeliveryService.class);
    private final JavaMailSender mailSender;
    private final VerificationDeliveryConfigService configService;
    private final boolean emailEnabled;
    private final String emailFrom;
    private final String mailUsername;
    private final String smsWebhookUrl;
    private final String smsWebhookToken;
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public VerificationCodeDeliveryService(
            JavaMailSender mailSender,
            VerificationDeliveryConfigService configService,
            @Value("${app.verification.email-enabled:false}") boolean emailEnabled,
            @Value("${app.verification.email-from:}") String emailFrom,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${app.verification.sms-webhook-url:}") String smsWebhookUrl,
            @Value("${app.verification.sms-webhook-token:}") String smsWebhookToken) {
        this.mailSender = mailSender;
        this.configService = configService;
        this.emailEnabled = emailEnabled;
        this.emailFrom = emailFrom;
        this.mailUsername = mailUsername;
        this.smsWebhookUrl = smsWebhookUrl;
        this.smsWebhookToken = smsWebhookToken;
    }

    public void deliver(String type, String place, String code, String scene) {
        if ("EMAIL".equals(type)) {
            deliverEmail(place, code, scene);
            return;
        }
        deliverSms(place, code, scene);
    }

    public void validateConfigured(String type) {
        VerificationDeliveryConfig config = configService.current();
        if ("EMAIL".equals(type)) {
            String sender = config.emailEnabled() ? config.emailFrom()
                    : (StringUtils.hasText(emailFrom) ? emailFrom : mailUsername);
            if ((!config.emailEnabled() && !emailEnabled) || !StringUtils.hasText(sender)) {
                throw new ApiException("邮箱验证码服务尚未配置，请联系管理员");
            }
            return;
        }
        if (config.smsEnabled() && "ALIYUN_PNVS".equals(config.smsProvider())) {
            if (!StringUtils.hasText(config.aliyunAccessKeyId())
                    || !StringUtils.hasText(config.aliyunAccessKeySecret())
                    || !StringUtils.hasText(config.aliyunSignName())
                    || !StringUtils.hasText(config.aliyunTemplateCode())) {
                throw new ApiException("阿里云 PNVS 短信认证配置不完整，请联系管理员");
            }
            return;
        }
        String webhookUrl = config.smsEnabled() ? config.smsWebhookUrl() : smsWebhookUrl;
        if ((!config.smsEnabled() && !StringUtils.hasText(smsWebhookUrl)) || !StringUtils.hasText(webhookUrl)) {
            throw new ApiException("短信验证码服务尚未配置，请联系管理员");
        }
    }

    public void deliverPlainEmail(String recipient, String subject, String content) {
        VerificationDeliveryConfig config = configService.current();
        if (!config.emailEnabled() && !emailEnabled) throw new ApiException("邮件服务尚未配置");
        String sender = config.emailEnabled() ? config.emailFrom()
                : (StringUtils.hasText(emailFrom) ? emailFrom : mailUsername);
        if (!StringUtils.hasText(sender)) throw new ApiException("邮件发件人尚未配置");
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(content);
            (config.emailEnabled() ? dynamicMailSender(config) : mailSender).send(message);
        } catch (RuntimeException exception) {
            log.error("shop order email delivery failed. recipient={}, error={}", maskEmail(recipient), rootMessage(exception));
            throw new ApiException("订单邮件发送失败");
        }
    }

    private void deliverEmail(String place, String code, String scene) {
        long startedAt = System.nanoTime();
        VerificationDeliveryConfig config=configService.current();
        if (!config.emailEnabled()&&!emailEnabled) {
            throw new ApiException("邮箱验证码服务尚未配置，请联系管理员");
        }
        String sender = config.emailEnabled()?config.emailFrom():(StringUtils.hasText(emailFrom) ? emailFrom : mailUsername);
        if (!StringUtils.hasText(sender)) throw new ApiException("验证码发件人尚未配置");
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(place);
            message.setSubject("Poetize Companion 验证码");
            message.setText("你的验证码是 " + code + "，5 分钟内有效。场景：" + scene + "。请勿向他人泄露。");
            (config.emailEnabled()?dynamicMailSender(config):mailSender).send(message);
            log.info("verification email delivered. recipient={}, durationMs={}",
                    maskEmail(place), elapsedMillis(startedAt));
        } catch (RuntimeException exception) {
            log.error("verification email delivery failed. recipient={}, error={}",
                    maskEmail(place), rootMessage(exception));
            throw new ApiException("邮箱验证码发送失败，请稍后再试");
        }
    }

    private String maskEmail(String email) {
        int separator = email.indexOf('@');
        if (separator <= 1) return "***";
        return email.charAt(0) + "***" + email.substring(separator);
    }

    private String rootMessage(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) current = current.getCause();
        return current.getClass().getSimpleName() + ": " + current.getMessage();
    }

    private long elapsedMillis(long startedAt) {
        return Duration.ofNanos(System.nanoTime() - startedAt).toMillis();
    }

    private void deliverSms(String place, String code, String scene) {
        VerificationDeliveryConfig config=configService.current();
        if (config.smsEnabled() && "ALIYUN_PNVS".equals(config.smsProvider())) {
            deliverAliyunPnvs(config, place, code, scene);
            return;
        }
        String webhookUrl=config.smsEnabled()?config.smsWebhookUrl():smsWebhookUrl;
        String webhookToken=config.smsEnabled()?config.smsWebhookToken():smsWebhookToken;
        if ((!config.smsEnabled()&&!StringUtils.hasText(smsWebhookUrl))||!StringUtils.hasText(webhookUrl)) {
            throw new ApiException("短信验证码服务尚未配置，请联系管理员");
        }
        String payload = String.format(
                "{\"phoneNumber\":\"%s\",\"code\":\"%s\",\"scene\":\"%s\"}",
                place, code, scene);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(webhookUrl))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload));
        if (StringUtils.hasText(webhookToken)) {
            builder.header("Authorization", "Bearer " + webhookToken);
        }
        try {
            HttpResponse<Void> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ApiException("短信验证码发送失败，请稍后再试");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ApiException("短信验证码发送被中断");
        } catch (java.io.IOException | IllegalArgumentException exception) {
            throw new ApiException("短信验证码发送失败，请检查发送服务配置");
        }
    }

    private void deliverAliyunPnvs(
            VerificationDeliveryConfig deliveryConfig,
            String phoneNumber,
            String code,
            String scene) {
        long startedAt = System.nanoTime();
        try {
            Config sdkConfig = new Config()
                    .setAccessKeyId(deliveryConfig.aliyunAccessKeyId())
                    .setAccessKeySecret(deliveryConfig.aliyunAccessKeySecret())
                    .setEndpoint("dypnsapi.aliyuncs.com");
            com.aliyun.dypnsapi20170525.Client client =
                    new com.aliyun.dypnsapi20170525.Client(sdkConfig);
            SendSmsVerifyCodeRequest request = new SendSmsVerifyCodeRequest()
                    .setPhoneNumber(phoneNumber)
                    .setSignName(deliveryConfig.aliyunSignName())
                    .setTemplateCode(deliveryConfig.aliyunTemplateCode())
                    .setTemplateParam("{\"code\":\"" + code + "\",\"min\":\"5\"}")
                    .setValidTime(300L)
                    .setInterval(60L)
                    .setDuplicatePolicy(1L)
                    .setAutoRetry(1L)
                    .setReturnVerifyCode(false)
                    .setOutId("companion-" + scene + "-" + System.currentTimeMillis());
            SendSmsVerifyCodeResponse response = client.sendSmsVerifyCode(request);
            if (response == null || response.getBody() == null
                    || !Boolean.TRUE.equals(response.getBody().getSuccess())
                    || !"OK".equalsIgnoreCase(response.getBody().getCode())) {
                String message = response != null && response.getBody() != null
                        ? response.getBody().getMessage() : "阿里云未返回有效响应";
                throw new ApiException("阿里云短信认证发送失败：" + message);
            }
            log.info("verification sms delivered by Aliyun PNVS. phone={}, durationMs={}",
                    maskPhone(phoneNumber), elapsedMillis(startedAt));
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            log.error("Aliyun PNVS delivery failed. phone={}, error={}",
                    maskPhone(phoneNumber), rootMessage(exception));
            throw new ApiException("阿里云短信认证发送失败，请检查密钥、RAM 权限、系统签名和模板 CODE");
        }
    }

    private String maskPhone(String phoneNumber) {
        return phoneNumber != null && phoneNumber.length() == 11
                ? phoneNumber.substring(0, 3) + "****" + phoneNumber.substring(7) : "***";
    }

    private JavaMailSender dynamicMailSender(VerificationDeliveryConfig config){
        JavaMailSenderImpl sender=new JavaMailSenderImpl();sender.setHost(config.smtpHost());sender.setPort(config.smtpPort());sender.setUsername(config.smtpUsername());sender.setPassword(config.smtpPassword());sender.setDefaultEncoding(StandardCharsets.UTF_8.name());
        java.util.Properties properties=sender.getJavaMailProperties();properties.put("mail.smtp.auth",String.valueOf(config.smtpAuth()));properties.put("mail.smtp.ssl.enable",String.valueOf(config.smtpSslEnabled()));properties.put("mail.smtp.starttls.enable",String.valueOf(config.smtpStarttlsEnabled()));properties.put("mail.smtp.starttls.required",String.valueOf(config.smtpStarttlsRequired()));properties.put("mail.smtp.connectiontimeout","10000");properties.put("mail.smtp.timeout","10000");properties.put("mail.smtp.writetimeout","10000");return sender;
    }
}
