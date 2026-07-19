package com.companion.server.user;

import java.time.LocalDateTime;

public record VerificationDeliveryConfigView(
        boolean emailEnabled,String smtpHost,int smtpPort,String smtpUsername,boolean smtpPasswordConfigured,String emailFrom,
        boolean smtpAuth,boolean smtpSslEnabled,boolean smtpStarttlsEnabled,boolean smtpStarttlsRequired,
        boolean smsEnabled,String smsProvider,String smsWebhookUrl,boolean smsWebhookTokenConfigured,
        String aliyunAccessKeyId,boolean aliyunAccessKeySecretConfigured,String aliyunSignName,String aliyunTemplateCode,
        LocalDateTime updateTime) {}
