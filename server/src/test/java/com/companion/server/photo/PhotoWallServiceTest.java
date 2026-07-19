package com.companion.server.photo;

import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.companion.server.comment.CommentRepository;
import com.companion.server.engagement.InteractionService;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class PhotoWallServiceTest {

    @Test
    void clearsEngagementBeforeDeletingPhoto() {
        PhotoWallRepository photoRepository = mock(PhotoWallRepository.class);
        InteractionService interactionService = mock(InteractionService.class);
        CommentRepository commentRepository = mock(CommentRepository.class);
        PhotoWallService service = new PhotoWallService(
                photoRepository, interactionService, commentRepository, "./target/test-uploads");
        LocalDateTime now = LocalDateTime.now();
        PhotoWallEntity photo = new PhotoWallEntity(
                9L, 2L, "admin", "photo.jpg", "/uploads/photos/missing.jpg", "",
                "APPROVED", true, 128L, now, now);
        when(photoRepository.findById(9L)).thenReturn(Optional.of(photo));

        service.deleteAdminPhoto(9L);

        InOrder order = inOrder(commentRepository, interactionService, photoRepository);
        order.verify(commentRepository).deleteBySource(9L, "PHOTO");
        order.verify(interactionService).deletePhotoLikes(9L);
        order.verify(photoRepository).deleteById(9L);
    }
}
