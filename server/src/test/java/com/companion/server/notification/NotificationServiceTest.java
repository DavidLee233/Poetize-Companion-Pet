package com.companion.server.notification;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private NotificationRepository repository;
    private NotificationService service;

    @BeforeEach
    void setUp() {
        repository = mock(NotificationRepository.class);
        service = new NotificationService(repository);
    }

    @Test
    void doesNotNotifyForOwnLike() {
        service.syncLike(true, 3L, 3L, "ARTICLE", 9L, "文章");

        verify(repository, never()).upsert(3L, 3L, "ARTICLE_LIKE", "ARTICLE", 9L, "文章", 0L, "");
    }

    @Test
    void createsReplyWithConcreteText() {
        service.createComment(4L, 3L, "ARTICLE", 9L, "文章", 12L, "具体回复文字", true);

        verify(repository).upsert(4L, 3L, "COMMENT_REPLY", "ARTICLE", 9L, "文章", 12L, "具体回复文字");
    }

    @Test
    void removesLikeMessageWhenLikeIsCancelled() {
        service.syncLike(false, 4L, 3L, "PHOTO", 8L, "照片");

        verify(repository).deleteEvent(4L, 3L, "PHOTO_LIKE", "PHOTO", 8L, 0L);
    }
}
