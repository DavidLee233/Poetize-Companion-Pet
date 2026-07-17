package com.companion.server.engagement;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleRepository;
import com.companion.server.comment.CommentRepository;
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

    public InteractionService(
            InteractionRepository interactionRepository,
            ArticleRepository articleRepository,
            CommentRepository commentRepository) {
        this.interactionRepository = interactionRepository;
        this.articleRepository = articleRepository;
        this.commentRepository = commentRepository;
    }

    @Transactional
    public ToggleLikeResponse toggleArticleLike(Long articleId, Long userId) {
        ensureArticleExists(articleId);
        return interactionRepository.toggleArticleLike(articleId, userId);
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

    public boolean hasCommentLike(Long commentId, Long userId) {
        return interactionRepository.hasCommentLike(commentId, userId);
    }

    public List<ArticleReactionSummary> listArticleReactions(Long articleId, Long userId) {
        return interactionRepository.listArticleReactionSummary(articleId, userId);
    }

    private void ensureArticleExists(Long articleId) {
        if (articleRepository.findById(articleId).isEmpty()) {
            throw new ApiException("文章不存在");
        }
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
