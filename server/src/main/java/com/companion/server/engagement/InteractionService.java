package com.companion.server.engagement;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleRepository;
import com.companion.server.comment.CommentRepository;
import com.companion.server.photo.PhotoWallRepository;
import com.companion.server.notification.NotificationService;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class InteractionService {

    private static final Set<String> SUPPORTED_REACTIONS = Set.of("LIKE", "LOVE", "LAUGH", "WOW", "HUG");

    private final InteractionRepository interactionRepository;
    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;
    private final PhotoWallRepository photoWallRepository;
    private final NotificationService notificationService;

    public InteractionService(
            InteractionRepository interactionRepository,
            ArticleRepository articleRepository,
            CommentRepository commentRepository,
            PhotoWallRepository photoWallRepository,
            NotificationService notificationService) {
        this.interactionRepository = interactionRepository;
        this.articleRepository = articleRepository;
        this.commentRepository = commentRepository;
        this.photoWallRepository = photoWallRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ToggleLikeResponse toggleArticleLike(Long articleId, Long userId) {
        var article = articleRepository.findById(articleId).orElseThrow(() -> new ApiException("文章不存在"));
        ToggleLikeResponse result = interactionRepository.toggleArticleLike(articleId, userId);
        notificationService.syncLike(result.liked(), article.userId(), userId, "ARTICLE", articleId, article.articleTitle());
        return result;
    }

    @Transactional
    public ToggleLikeResponse togglePhotoLike(Long photoId, Long userId) {
        var photo = ensurePhotoPublic(photoId);
        ToggleLikeResponse result = interactionRepository.togglePhotoLike(photoId, userId);
        notificationService.syncLike(result.liked(), photo.userId(), userId, "PHOTO", photoId, photo.photoName());
        return result;
    }

    @Transactional
    public ToggleLikeResponse toggleCommentLike(Long commentId, Long userId) {
        if (commentRepository.findById(commentId).isEmpty()) {
            throw new ApiException("评论不存在");
        }
        return interactionRepository.toggleCommentLike(commentId, userId);
    }

    @Transactional
    public List<ArticleReactionSummary> toggleArticleReaction(Long articleId, Long userId, String reactionType) {
        ensureArticleExists(articleId);
        String normalized = normalizeReactionType(reactionType);
        return interactionRepository.toggleArticleReaction(articleId, userId, normalized);
    }

    public boolean hasArticleLike(Long articleId, Long userId) {
        return interactionRepository.hasArticleLike(articleId, userId);
    }

    public boolean hasPhotoLike(Long photoId, Long userId) {
        return interactionRepository.hasPhotoLike(photoId, userId);
    }

    public boolean hasCommentLike(Long commentId, Long userId) {
        return interactionRepository.hasCommentLike(commentId, userId);
    }

    public int countPhotoLikes(Long photoId) {
        return interactionRepository.countPhotoLikes(photoId);
    }

    public void deletePhotoLikes(Long photoId) {
        interactionRepository.deletePhotoLikes(photoId);
    }

    public List<ArticleReactionSummary> listArticleReactions(Long articleId, Long userId) {
        return interactionRepository.listArticleReactionSummary(articleId, userId);
    }

    private void ensureArticleExists(Long articleId) {
        if (articleRepository.findById(articleId).isEmpty()) {
            throw new ApiException("文章不存在");
        }
    }

    private com.companion.server.photo.PhotoWallEntity ensurePhotoPublic(Long photoId) {
        var photo = photoWallRepository.findById(photoId)
                .orElseThrow(() -> new ApiException("照片不存在"));
        if (!"APPROVED".equalsIgnoreCase(photo.auditStatus()) || !Boolean.TRUE.equals(photo.visibleStatus())) {
            throw new ApiException("当前照片暂不可点赞");
        }
        return photo;
    }

    private String normalizeReactionType(String reactionType) {
        if (!StringUtils.hasText(reactionType)) {
            throw new ApiException("表情类型不能为空");
        }
        String normalized = reactionType.trim().toUpperCase();
        if (!SUPPORTED_REACTIONS.contains(normalized)) {
            throw new ApiException("暂不支持该表情类型");
        }
        return normalized;
    }
}
