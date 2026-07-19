package com.companion.server.user;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;

class VerificationCodeDeliveryServiceTest {

    @Test
    void rejectsEmailWhenRealSmtpDeliveryIsNotConfigured() {
        JavaMailSender sender = mock(JavaMailSender.class);
        VerificationDeliveryConfigService configService = disabledDatabaseConfig();
        VerificationCodeDeliveryService service = new VerificationCodeDeliveryService(
                sender, configService, false, "", "", "", "");

        assertThrows(ApiException.class,
                () -> service.deliver("EMAIL", "user@example.com", "123456", "LOGIN"));

        verify(sender, never()).send(org.mockito.ArgumentMatchers.any(org.springframework.mail.SimpleMailMessage.class));
    }

    @Test
    void sendsCodeThroughConfiguredMailSender() {
        JavaMailSender sender = mock(JavaMailSender.class);
        VerificationDeliveryConfigService configService = disabledDatabaseConfig();
        VerificationCodeDeliveryService service = new VerificationCodeDeliveryService(
                sender, configService, true, "sender@example.com", "", "", "");

        service.deliver("EMAIL", "user@example.com", "123456", "LOGIN");

        verify(sender).send(org.mockito.ArgumentMatchers.any(org.springframework.mail.SimpleMailMessage.class));
    }

    private VerificationDeliveryConfigService disabledDatabaseConfig() {
        VerificationDeliveryConfigService configService = mock(VerificationDeliveryConfigService.class);
        when(configService.current()).thenReturn(new VerificationDeliveryConfig(
                false, "", 465, "", "", "",
                true, true, false, false,
                false, "WEBHOOK", "", "", "", "", "", ""));
        return configService;
    }
}
