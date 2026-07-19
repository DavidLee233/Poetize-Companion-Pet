package com.companion.server.comment;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleEntity;
import com.companion.server.article.ArticleRepository;
import com.companion.server.common.PageRequest;
import com.companion.server.common.PageResponse;
import com.companion.server.engagement.InteractionService;
import com.companion.server.photo.PhotoWallEntity;
import com.companion.server.photo.PhotoWallRepository;
import com.companion.server.notification.NotificationService;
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
    private final PhotoWallRepository photoWallRepository;
    private final UserRepository userRepository;
    private final InteractionService interactionService;
    private final NotificationService notificationService;

    public CommentService(
            CommentRepository commentRepository,
            ArticleRepository articleRepository,
            PhotoWallRepository photoWallRepository,
            UserRepository userRepository,
            InteractionService interactionService,
            NotificationService notificationService) {
        this.commentRepository = commentRepository;
        this.articleRepository = articleRepository;
        this.photoWallRepository = photoWallRepository;
        this.userRepository = userRepository;
        this.interactionService = interactionService;
        this.notificationService = notificationService;
    }

    @Transactional
    public CommentView create(Long userId, SaveCommentRequest request) {
        SaveCommentRequest normalized = normalize(request);
        ensureCommentAllowed(normalized.source(), normalized.type());
        CommentRepository.CommentRow parent = resolveParent(normalized);
        if (parent != null) {
            normalized = new SaveCommentRequest(normalized.source(), normalized.type(), parent.id(), parent.userId(),
                    normalized.floorCommentId() == null ? parent.id() : normalized.floorCommentId(),
                    normalized.commentContent(), normalized.commentInfo());
        }
        Long commentId = commentRepository.insert(userId, normalized);
        CommentRepository.CommentRow row = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException("评论保存失败"));
        createNotifications(userId, normalized, row, parent);
        return buildCommentView(row, List.of(), userId);
    }

    private CommentRepository.CommentRow resolveParent(SaveCommentRequest request) {
        if (request.parentCommentId() == null || request.parentCommentId() == 0) return null;
        CommentRepository.CommentRow parent = commentRepository.findById(request.parentCommentId())
                .orElseThrow(() -> new ApiException("被回复的评论不存在"));
        if (!parent.source().equals(request.source()) || !parent.type().equals(request.type())) {
            throw new ApiException("被回复的评论不属于当前内容");
        }
        return parent;
    }

    private void createNotifications(Long actorId, SaveCommentRequest request, CommentRepository.CommentRow row,
                                     CommentRepository.CommentRow parent) {
        Long ownerId;
        String title;
        if ("ARTICLE".equals(request.type())) {
            ArticleEntity article = articleRepository.findById(request.source()).orElseThrow();
            ownerId = article.userId();
            title = article.articleTitle();
        } else {
            PhotoWallEntity photo = photoWallRepository.findById(request.source()).orElseThrow();
            ownerId = photo.userId();
            title = photo.photoName();
        }
        Long replyRecipient = parent == null ? null : parent.userId();
        if (replyRecipient != null) {
            notificationService.createComment(replyRecipient, actorId, request.type(), request.source(), title,
                    row.id(), row.commentContent(), true);
        }
        if (!ownerId.equals(replyRecipient)) {
            notificationService.createComment(ownerId, actorId, request.type(), request.source(), title,
                    row.id(), row.commentContent(), false);
        }
    }

    @Transactional
    public void delete(Long commentId, Long userId) {
        CommentRepository.CommentRow target = commentRepository.findById(commentId)
                .orElseThrow(() -> new ApiException("评论不存在或无权删除"));
        if (!target.userId().equals(userId)) {
            throw new ApiException("评论不存在或无权删除");
        }
        List<Long> commentIds = commentRepository.findDescendantIds(commentId);
        notificationService.deleteByCommentIds(commentIds);
        commentRepository.deleteLikes(commentIds);
        commentRepository.deleteAll(commentIds);
    }

    public int count(Long source, String type) {
        String normalizedType = normalizeType(type);
        ensureCommentAllowed(source, normalizedType);
        return commentRepository.countBySource(source, normalizedType);
    }

    public PageResponse<CommentView> list(Long source, String type, Integer page, Integer size, Long currentUserId) {
        String normalizedType = normalizeType(type);
        ensureCommentAllowed(source, normalizedType);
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

    private void ensureCommentAllowed(Long source, String type) {
        if ("ARTICLE".equals(type)) {
            ArticleEntity article = articleRepository.findById(source)
                    .orElseThrow(() -> new ApiException("文章不存在"));
            if (!Boolean.TRUE.equals(article.commentStatus())) {
                throw new ApiException("该文章已关闭评论");
            }
            return;
        }
        if ("PHOTO".equals(type)) {
            PhotoWallEntity photo = photoWallRepository.findById(source)
                    .orElseThrow(() -> new ApiException("照片不存在"));
            if (!"APPROVED".equalsIgnoreCase(photo.auditStatus()) || !Boolean.TRUE.equals(photo.visibleStatus())) {
                throw new ApiException("当前照片暂不开放评论");
            }
            return;
        }
        throw new ApiException("当前仅支持文章和照片评论");
    }

    private SaveCommentRequest normalize(SaveCommentRequest request) {
        String content = request.commentContent() == null ? null : request.commentContent().trim();
        if (!StringUtils.hasText(content)) {
            throw new ApiException("评论内容不能为空");
        }
        return new SaveCommentRequest(
                request.source(),
                normalizeType(request.type()),
                request.parentCommentId(),
                request.parentUserId(),
                request.floorCommentId(),
                content,
                request.commentInfo());
    }

    private String normalizeType(String type) {
        if (!StringUtils.hasText(type)) {
            throw new ApiException("评论类型不能为空");
        }
        return type.trim().toUpperCase();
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
