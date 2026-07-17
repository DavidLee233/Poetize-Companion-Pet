package com.companion.server.article;

import com.companion.server.api.ApiException;
import com.companion.server.common.PageResponse;
import com.companion.server.engagement.InteractionService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class ArticleService {

    private final ArticleRepository articleRepository;
    private final InteractionService interactionService;

    public ArticleService(ArticleRepository articleRepository, InteractionService interactionService) {
        this.articleRepository = articleRepository;
        this.interactionService = interactionService;
    }

    @Transactional
    public ArticleDetail create(Long userId, SaveArticleRequest request) {
        validate(request);
        Long articleId = articleRepository.insert(userId, normalize(request));
        return getById(articleId, false, userId);
    }

    @Transactional
    public ArticleDetail update(Long articleId, Long userId, SaveArticleRequest request) {
        validate(request);
        ArticleEntity entity = articleRepository.findById(articleId)
                .orElseThrow(() -> new ApiException("文章不存在"));
        if (!entity.userId().equals(userId)) {
            throw new ApiException("只能修改自己的文章");
        }
        articleRepository.update(articleId, userId, normalize(request));
        return getById(articleId, false, userId);
    }

    @Transactional
    public ArticleDetail updateAsAdmin(Long articleId, SaveArticleRequest request, Long currentUserId) {
        validate(request);
        if (articleRepository.updateAsAdmin(articleId, normalize(request)) == 0) {
            throw new ApiException("文章不存在");
        }
        return getById(articleId, false, currentUserId);
    }

    @Transactional
    public void delete(Long articleId, Long userId) {
        if (articleRepository.delete(articleId, userId) == 0) {
            throw new ApiException("文章不存在或无权删除");
        }
    }

    @Transactional
    public void deleteAsAdmin(Long articleId) {
        if (articleRepository.deleteAsAdmin(articleId) == 0) {
            throw new ApiException("文章不存在");
        }
    }

    public PageResponse<ArticleSummary> list(ArticleQuery query) {
        return articleRepository.list(query);
    }

    public ArticleDetail getById(Long articleId, boolean increaseView, Long currentUserId) {
        ArticleDetail detail = articleRepository.findDetailById(articleId)
                .orElseThrow(() -> new ApiException("文章不存在"));
        if (increaseView) {
            articleRepository.incrementViewCount(articleId);
            detail = articleRepository.findDetailById(articleId).orElse(detail);
        }
        return enrichDetail(detail, currentUserId);
    }

    public Map<Long, List<ArticleSummary>> listBySort() {
        Map<Long, List<ArticleSummary>> result = new LinkedHashMap<>();
        for (Long sortId : articleRepository.findAllSortIds()) {
            result.put(sortId, articleRepository.listBySort(sortId, 6));
        }
        return result;
    }

    @Transactional
    public void changeArticleStatus(Long articleId, Long userId, Boolean commentStatus, Boolean recommendStatus) {
        if (commentStatus == null && recommendStatus == null) {
            throw new ApiException("至少提供一个文章状态字段");
        }
        int updated = articleRepository.updateArticleStatus(articleId, userId, commentStatus, recommendStatus);
        if (updated == 0) {
            throw new ApiException("文章不存在或无权修改");
        }
    }

    private void validate(SaveArticleRequest request) {
        if (!StringUtils.hasText(request.viewType())) {
            throw new ApiException("文章访问类型不能为空");
        }
        if (!List.of("PUBLIC", "PASSWORD", "USER_LEVEL").contains(request.viewType().trim().toUpperCase())) {
            throw new ApiException("不支持的文章访问类型");
        }
        if (!"PUBLIC".equalsIgnoreCase(request.viewType()) && !StringUtils.hasText(request.viewValue())) {
            throw new ApiException("当前文章访问类型必须提供访问参数");
        }
    }

    private SaveArticleRequest normalize(SaveArticleRequest request) {
        return new SaveArticleRequest(
                request.articleTitle().trim(),
                request.articleContent().trim(),
                request.articleCover(),
                request.videoUrl(),
                request.viewValue(),
                request.tips(),
                request.viewType().trim().toUpperCase(),
                request.commentStatus() == null ? Boolean.TRUE : request.commentStatus(),
                request.recommendStatus() == null ? Boolean.FALSE : request.recommendStatus(),
                request.sortId(),
                request.labelId());
    }

    private ArticleDetail enrichDetail(ArticleDetail detail, Long currentUserId) {
        return new ArticleDetail(
                detail.id(),
                detail.userId(),
                detail.username(),
                detail.sortId(),
                detail.sortName(),
                detail.labelId(),
                detail.labelName(),
                detail.articleCover(),
                detail.articleTitle(),
                detail.articleContent(),
                detail.videoUrl(),
                detail.viewType(),
                detail.tips(),
                detail.commentStatus(),
                detail.recommendStatus(),
                detail.viewCount(),
                detail.likeCount(),
                interactionService.hasArticleLike(detail.id(), currentUserId),
                detail.commentCount(),
                interactionService.listArticleReactions(detail.id(), currentUserId),
                detail.createTime(),
                detail.updateTime());
    }
}
