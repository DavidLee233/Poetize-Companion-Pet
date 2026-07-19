package com.companion.server.comment;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleRepository;
import com.companion.server.engagement.InteractionService;
import com.companion.server.notification.NotificationService;
import com.companion.server.photo.PhotoWallRepository;
import com.companion.server.user.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class CommentServiceTest {

    private CommentRepository commentRepository;
    private NotificationService notificationService;
    private CommentService service;

    @BeforeEach
    void setUp() {
        commentRepository = mock(CommentRepository.class);
        notificationService = mock(NotificationService.class);
        service = new CommentService(commentRepository, mock(ArticleRepository.class), mock(PhotoWallRepository.class),
                mock(UserRepository.class), mock(InteractionService.class), notificationService);
    }

    @Test
    void physicallyDeletesOwnedCommentAndEveryDescendant() {
        CommentRepository.CommentRow root = row(10L, 3L);
        List<Long> ids = List.of(10L, 11L, 12L);
        when(commentRepository.findById(10L)).thenReturn(Optional.of(root));
        when(commentRepository.findDescendantIds(10L)).thenReturn(ids);

        service.delete(10L, 3L);

        InOrder order = inOrder(notificationService, commentRepository);
        order.verify(notificationService).deleteByCommentIds(ids);
        order.verify(commentRepository).deleteLikes(ids);
        order.verify(commentRepository).deleteAll(ids);
    }

    @Test
    void rejectsDeletingAnotherUsersComment() {
        when(commentRepository.findById(10L)).thenReturn(Optional.of(row(10L, 4L)));

        assertThrows(ApiException.class, () -> service.delete(10L, 3L));

        verify(commentRepository, never()).findDescendantIds(10L);
        verify(notificationService, never()).deleteByCommentIds(List.of(10L));
    }

    private CommentRepository.CommentRow row(Long id, Long userId) {
        return new CommentRepository.CommentRow(id, 163L, 0L, "ARTICLE", userId, null, 0,
                "测试评论", "root", id, LocalDateTime.now());
    }
}
