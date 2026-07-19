package com.companion.server.user;

public record VerificationDeliveryConfig(
        boolean emailEnabled,String smtpHost,int smtpPort,String smtpUsername,String smtpPassword,String emailFrom,
        boolean smtpAuth,boolean smtpSslEnabled,boolean smtpStarttlsEnabled,boolean smtpStarttlsRequired,
        boolean smsEnabled,String smsProvider,String smsWebhookUrl,String smsWebhookToken,
        String aliyunAccessKeyId,String aliyunAccessKeySecret,String aliyunSignName,String aliyunTemplateCode) {}
