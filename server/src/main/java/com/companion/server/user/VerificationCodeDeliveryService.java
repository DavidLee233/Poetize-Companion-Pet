package com.companion.server.user;

import com.companion.server.api.ApiException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class VerificationCodeDeliveryService {

    private static final Logger log = LoggerFactory.getLogger(VerificationCodeDeliveryService.class);
    private final JavaMailSender mailSender;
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
            @Value("${app.verification.email-enabled:false}") boolean emailEnabled,
            @Value("${app.verification.email-from:}") String emailFrom,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${app.verification.sms-webhook-url:}") String smsWebhookUrl,
            @Value("${app.verification.sms-webhook-token:}") String smsWebhookToken) {
        this.mailSender = mailSender;
        this.emailEnabled = emailEnabled;
        this.emailFrom = emailFrom;
        this.mailUsername = mailUsername;
        this.smsWebhookUrl = smsWebhookUrl;
        this.smsWebhookToken = smsWebhookToken;
    }

    public void deliver(String type, String place, String code, String scene, boolean debugMode) {
        if ("EMAIL".equals(type)) {
            deliverEmail(place, code, scene, debugMode);
            return;
        }
        deliverSms(place, code, scene, debugMode);
    }

    private void deliverEmail(String place, String code, String scene, boolean debugMode) {
        if (!emailEnabled) {
            if (!debugMode) throw new ApiException("邮箱验证码服务尚未配置");
            return;
        }
        String sender = StringUtils.hasText(emailFrom) ? emailFrom : mailUsername;
        if (!StringUtils.hasText(sender)) throw new ApiException("验证码发件人尚未配置");
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(sender);
            message.setTo(place);
            message.setSubject("Poetize Companion 验证码");
            message.setText("你的验证码是 " + code + "，5 分钟内有效。场景：" + scene + "。请勿向他人泄露。");
            mailSender.send(message);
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

    private void deliverSms(String place, String code, String scene, boolean debugMode) {
        if (!StringUtils.hasText(smsWebhookUrl)) {
            if (!debugMode) throw new ApiException("短信验证码服务尚未配置");
            return;
        }
        String payload = String.format(
                "{\"phoneNumber\":\"%s\",\"code\":\"%s\",\"scene\":\"%s\"}",
                place, code, scene);
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(smsWebhookUrl))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload));
        if (StringUtils.hasText(smsWebhookToken)) {
            builder.header("Authorization", "Bearer " + smsWebhookToken);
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
}
