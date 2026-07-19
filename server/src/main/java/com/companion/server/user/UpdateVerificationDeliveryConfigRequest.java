package com.companion.server.user;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record UpdateVerificationDeliveryConfigRequest(
        boolean emailEnabled,String smtpHost,@Min(1) @Max(65535) int smtpPort,String smtpUsername,String smtpPassword,
        boolean clearSmtpPassword,String emailFrom,boolean smtpAuth,boolean smtpSslEnabled,
        boolean smtpStarttlsEnabled,boolean smtpStarttlsRequired,boolean smsEnabled,String smsProvider,
        String smsWebhookUrl,String smsWebhookToken,boolean clearSmsWebhookToken,
        String aliyunAccessKeyId,String aliyunAccessKeySecret,boolean clearAliyunAccessKeySecret,
        String aliyunSignName,String aliyunTemplateCode) {}
