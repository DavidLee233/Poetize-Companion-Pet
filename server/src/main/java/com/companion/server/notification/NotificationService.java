package com.companion.server.notification;

import com.companion.server.api.ApiException;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final NotificationRepository repository;

    public NotificationService(NotificationRepository repository) {
        this.repository = repository;
    }

    public void syncLike(boolean liked, Long recipientId, Long actorId, String sourceType, Long sourceId, String title) {
        if (recipientId == null || recipientId.equals(actorId)) return;
        String eventType = sourceType + "_LIKE";
        if (liked) repository.upsert(recipientId, actorId, eventType, sourceType, sourceId, title, 0L, "");
        else repository.deleteEvent(recipientId, actorId, eventType, sourceType, sourceId, 0L);
    }

    public void createComment(Long recipientId, Long actorId, String sourceType, Long sourceId,
                              String title, Long commentId, String content, boolean reply) {
        if (recipientId == null || recipientId.equals(actorId)) return;
        repository.upsert(recipientId, actorId, reply ? "COMMENT_REPLY" : sourceType + "_COMMENT",
                sourceType, sourceId, title, commentId, content);
    }

    public void deleteByCommentIds(List<Long> commentIds) {
        repository.deleteByCommentIds(commentIds);
    }

    public PageResponse<InteractionNotification> list(Long userId, Boolean unreadOnly, Integer page, Integer size) {
        return repository.list(userId, Boolean.TRUE.equals(unreadOnly), new PageRequest(page, size));
    }

    public long unreadCount(Long userId) { return repository.unreadCount(userId); }

    public void markRead(Long id, Long userId) {
        if (repository.markRead(id, userId) == 0) throw new ApiException("互动消息不存在");
    }

    public void markAllRead(Long userId) { repository.markAllRead(userId); }
}
