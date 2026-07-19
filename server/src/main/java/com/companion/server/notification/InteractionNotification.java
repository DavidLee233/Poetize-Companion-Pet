package com.companion.server.notification;

import java.time.LocalDateTime;

public record InteractionNotification(
        Long id,
        Long recipientUserId,
        Long actorUserId,
        String actorUsername,
        String eventType,
        String sourceType,
        Long sourceId,
        String sourceTitle,
        Long commentId,
        String content,
        boolean read,
        LocalDateTime createTime) {
}
