package com.companion.server.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

class VerificationDeliveryQueueServiceTest {

    @Test
    void queuesTestEmailWithoutWaitingForSmtp() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        VerificationCodeDeliveryService delivery = mock(VerificationCodeDeliveryService.class);
        VerificationDeliveryQueueService queue = new VerificationDeliveryQueueService(jdbc, delivery);

        queue.enqueueTest("EMAIL", "user@example.com");

        verify(delivery).validateConfigured("EMAIL");
        verify(jdbc).update(contains("insert into verification_delivery_task"), any(MapSqlParameterSource.class));
    }

    @Test
    void sendsTestSmsImmediatelySoConfigurationErrorsReachAdmin() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        VerificationCodeDeliveryService delivery = mock(VerificationCodeDeliveryService.class);
        VerificationDeliveryQueueService queue = new VerificationDeliveryQueueService(jdbc, delivery);

        queue.enqueueTest("SMS", "13800138000");

        verify(delivery).validateConfigured("SMS");
        verify(delivery).deliver("SMS", "13800138000", "123456", "CONFIG_TEST");
    }

    @Test
    void workerClaimsAndDeliversPendingTask() {
        NamedParameterJdbcTemplate jdbc = mock(NamedParameterJdbcTemplate.class);
        VerificationCodeDeliveryService delivery = mock(VerificationCodeDeliveryService.class);
        VerificationDeliveryQueueService queue = new VerificationDeliveryQueueService(jdbc, delivery);
        when(jdbc.queryForList(contains("from verification_delivery_task"), any(MapSqlParameterSource.class)))
                .thenReturn(List.of(Map.of(
                        "id", 9L,
                        "delivery_type", "EMAIL",
                        "target", "user@example.com",
                        "code", "123456",
                        "scene", "LOGIN",
                        "attempts", 0)));
        when(jdbc.update(contains("set status='SENDING'"), any(MapSqlParameterSource.class))).thenReturn(1);

        queue.deliverPending();

        verify(delivery).deliver("EMAIL", "user@example.com", "123456", "LOGIN");
        verify(jdbc).update(contains("set status='SENT'"), any(MapSqlParameterSource.class));
    }
}
