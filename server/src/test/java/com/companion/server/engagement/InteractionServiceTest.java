package com.companion.server.engagement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleRepository;
import com.companion.server.comment.CommentRepository;
import com.companion.server.photo.PhotoWallEntity;
import com.companion.server.photo.PhotoWallRepository;
import com.companion.server.notification.NotificationService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InteractionServiceTest {

    private InteractionRepository interactionRepository;
    private PhotoWallRepository photoWallRepository;
    private InteractionService interactionService;

    @BeforeEach
    void setUp() {
        interactionRepository = mock(InteractionRepository.class);
        photoWallRepository = mock(PhotoWallRepository.class);
        interactionService = new InteractionService(
                interactionRepository,
                mock(ArticleRepository.class),
                mock(CommentRepository.class),
                photoWallRepository,
                mock(NotificationService.class));
    }

    @Test
    void rejectsLikeWhenPhotoIsNotApproved() {
        when(photoWallRepository.findById(8L)).thenReturn(Optional.of(photo("PENDING", true)));

        ApiException exception = assertThrows(ApiException.class, () -> interactionService.togglePhotoLike(8L, 3L));

        assertEquals("当前照片暂不可点赞", exception.getMessage());
        verify(interactionRepository, never()).togglePhotoLike(8L, 3L);
    }

    @Test
    void rejectsLikeWhenPhotoIsHidden() {
        when(photoWallRepository.findById(8L)).thenReturn(Optional.of(photo("APPROVED", false)));

        assertThrows(ApiException.class, () -> interactionService.togglePhotoLike(8L, 3L));

        verify(interactionRepository, never()).togglePhotoLike(8L, 3L);
    }

    @Test
    void togglesLikeForPublicPhoto() {
        ToggleLikeResponse expected = new ToggleLikeResponse(true, 4);
        when(photoWallRepository.findById(8L)).thenReturn(Optional.of(photo("APPROVED", true)));
        when(interactionRepository.togglePhotoLike(8L, 3L)).thenReturn(expected);

        assertEquals(expected, interactionService.togglePhotoLike(8L, 3L));
    }

    private PhotoWallEntity photo(String auditStatus, boolean visibleStatus) {
        LocalDateTime now = LocalDateTime.now();
        return new PhotoWallEntity(
                8L, 3L, "tester", "photo.jpg", "/uploads/photos/photo.jpg", "",
                auditStatus, visibleStatus, 128L, now, now);
    }
}
