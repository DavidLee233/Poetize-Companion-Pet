package com.companion.server.comment;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleEntity;
import com.companion.server.article.ArticleRepository;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import com.companion.server.engagement.InteractionService;
import com.companion.server.user.UserProfile;
import com.companion.server.user.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final ArticleRepository articleRepository;
    private final UserRepository userRepository;
    private final InteractionService interactionService;

    public CommentService(
            CommentRepository commentRepository,
            ArticleRepository articleRepository,
            UserRepository userRepository,
            InteractionService interactionService) {
        this.commentRepository = commentRepository;
        this.articleRepository = articleRepository;
        this.userRepository = userRepository;
        this.interactionService = interactionService;
    }

    @Transactional
    public CommentView create(Long userId, SaveCommentRequest request) {
        SaveCommentRequest normalized = normalize(request);
        ensureArticleCommentAllowed(normalized.source(), normalized.type());
        Long commentId = commentRepository.insert(userId, normalized);
        CommentRepository.CommentRow row = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException("评论保存失败"));
        return buildCommentView(row, List.of(), userId);
    }

    @Transactional
    public void delete(Long commentId, Long userId) {
        if (commentRepository.delete(commentId, userId) == 0) {
            throw new ApiException("评论不存在或无权删除");
        }
    }

    public int count(Long source, String type) {
        return commentRepository.countBySource(source, type.toUpperCase());
    }

    public PageResponse<CommentView> list(Long source, String type, Integer page, Integer size, Long currentUserId) {
        String normalizedType = type.toUpperCase();
        ensureArticleCommentAllowed(source, normalizedType);
        PageRequest pageRequest = new PageRequest(page, size);
        List<CommentRepository.CommentRow> roots = commentRepository.listRootComments(
                source,
                normalizedType,
                pageRequest.normalizedSize(),
                pageRequest.offset());
        List<CommentView> records = new ArrayList<>();
        for (CommentRepository.CommentRow row : roots) {
            List<CommentView> childComments = commentRepository.listChildComments(source, normalizedType, row.id())
                    .stream()
                    .filter(child -> !row.id().equals(child.id()))
                    .map(child -> buildCommentView(child, List.of(), currentUserId))
                    .toList();
            records.add(buildCommentView(row, childComments, currentUserId));
        }
        return new PageResponse<>(
                pageRequest.normalizedPage(),
                pageRequest.normalizedSize(),
                commentRepository.countRootComments(source, normalizedType),
                records);
    }

    private void ensureArticleCommentAllowed(Long source, String type) {
        if (!"ARTICLE".equals(type)) {
            throw new ApiException("当前仅支持文章评论");
        }
        ArticleEntity article = articleRepository.findById(source)
                .orElseThrow(() -> new ApiException("文章不存在"));
        if (!Boolean.TRUE.equals(article.commentStatus())) {
            throw new ApiException("评论功能已关闭");
        }
    }

    private SaveCommentRequest normalize(SaveCommentRequest request) {
        String content = request.commentContent() == null ? null : request.commentContent().trim();
        if (!StringUtils.hasText(content)) {
            throw new ApiException("评论内容不能为空");
        }
        return new SaveCommentRequest(
                request.source(),
                request.type().trim().toUpperCase(),
                request.parentCommentId(),
                request.parentUserId(),
                request.floorCommentId(),
                content,
                request.commentInfo());
    }

    private CommentView buildCommentView(CommentRepository.CommentRow row, List<CommentView> childComments, Long currentUserId) {
        UserProfile user = userRepository.findById(row.userId()).map(entity -> entity.toProfile()).orElse(null);
        String username = user == null ? "匿名用户" : user.username();
        String avatar = user == null ? null : user.avatar();

        String parentUsername = null;
        if (row.parentUserId() != null) {
            Optional<UserProfile> parentUser = userRepository.findById(row.parentUserId()).map(entity -> entity.toProfile());
            parentUsername = parentUser.map(UserProfile::username).orElse(null);
        }

        return new CommentView(
                row.id(),
                row.source(),
                row.type(),
                row.parentCommentId(),
                row.floorCommentId(),
                row.userId(),
                username,
                avatar,
                row.parentUserId(),
                parentUsername,
                row.commentContent(),
                row.commentInfo(),
                row.likeCount(),
                interactionService.hasCommentLike(row.id(), currentUserId),
                row.createTime(),
                childComments
        );
    }
}
