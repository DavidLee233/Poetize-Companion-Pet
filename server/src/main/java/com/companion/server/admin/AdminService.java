package com.companion.server.admin;

import com.companion.server.api.ApiException;
import com.companion.server.article.ArticleDetail;
import com.companion.server.article.ArticleService;
import com.companion.server.article.ArticleSummary;
import com.companion.server.article.SaveArticleRequest;
import com.companion.server.common.PageResponse;
import com.companion.server.user.LoginRequest;
import com.companion.server.user.UserAuthView;
import com.companion.server.user.UserProfile;
import com.companion.server.user.UserRepository;
import com.companion.server.user.UserService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

    public static final String DEFAULT_RESET_PASSWORD = "123456";

    private final UserService userService;
    private final UserRepository userRepository;
    private final AdminUserRepository adminUserRepository;
    private final AdminArticleRepository adminArticleRepository;
    private final AdminCommentRepository adminCommentRepository;
    private final ArticleService articleService;

    public AdminService(
            UserService userService,
            UserRepository userRepository,
            AdminUserRepository adminUserRepository,
            AdminArticleRepository adminArticleRepository,
            AdminCommentRepository adminCommentRepository,
            ArticleService articleService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.adminUserRepository = adminUserRepository;
        this.adminArticleRepository = adminArticleRepository;
        this.adminCommentRepository = adminCommentRepository;
        this.articleService = articleService;
    }

    public UserAuthView login(LoginRequest request) {
        return userService.adminLogin(request);
    }

    public PageResponse<AdminUserView> listUsers(AdminUserQuery query) {
        return adminUserRepository.list(query);
    }

    @Transactional
    public void updateUserStatus(UpdateUserStatusRequest request, Long currentAdminId) {
        guardAgainstSelfMutation(request.userId(), currentAdminId);
        adminUserRepository.updateStatus(request.userId(), request.enabled());
    }

    @Transactional
    public void updateUserType(UpdateUserTypeRequest request, Long currentAdminId) {
        guardAgainstSelfMutation(request.userId(), currentAdminId);
        if (!List.of(0, 1, 2).contains(request.userType())) {
            throw new ApiException("用户类型仅支持 0/1/2");
        }
        adminUserRepository.updateUserType(request.userId(), request.userType());
    }

    @Transactional
    public void updateUserLevel(UpdateUserLevelRequest request, Long currentAdminId) {
        guardAgainstSelfMutation(request.userId(), currentAdminId);
        if (request.userLevel() < 1 || request.userLevel() > 10) {
            throw new ApiException("用户等级范围为 1-10");
        }
        adminUserRepository.updateUserLevel(request.userId(), request.userLevel());
    }

    @Transactional
    public AdminUserView updateUserProfile(AdminUpdateUserProfileRequest request) {
        userService.updateIdentity(
                request.userId(), request.username(), request.email(), request.phoneNumber());
        return adminUserRepository.findById(request.userId())
                .orElseThrow(() -> new ApiException("用户不存在"));
    }

    public void updateUserPassword(AdminUpdateUserPasswordRequest request) {
        userService.updatePasswordAsAdmin(request.userId(), request.newPassword());
    }

    public void resetUserPassword(Long userId) {
        userService.updatePasswordAsAdmin(userId, DEFAULT_RESET_PASSWORD);
    }

    public PageResponse<ArticleSummary> listUserArticles(AdminArticleQuery query, Long currentUserId) {
        return adminArticleRepository.list(query, false, currentUserId);
    }

    public PageResponse<ArticleSummary> listBossArticles(AdminArticleQuery query, Long currentUserId) {
        return adminArticleRepository.list(query, true, currentUserId);
    }

    public ArticleDetail getArticleByIdForUser(Long articleId) {
        return articleService.getById(articleId, false, null);
    }

    public ArticleDetail updateArticle(Long articleId, SaveArticleRequest request, Long currentUserId) {
        return articleService.updateAsAdmin(articleId, request, currentUserId);
    }

    public void deleteArticle(Long articleId) {
        articleService.deleteAsAdmin(articleId);
    }

    public PageResponse<AdminCommentView> listUserComments(AdminCommentQuery query, Long currentUserId) {
        return adminCommentRepository.list(query, false, currentUserId);
    }

    public PageResponse<AdminCommentView> listBossComments(AdminCommentQuery query, Long currentUserId) {
        return adminCommentRepository.list(query, true, currentUserId);
    }

    @Transactional
    public void changeOwnArticleStatus(Long articleId, UpdateArticleStatusRequest request, Long currentUserId) {
        articleService.changeArticleStatus(articleId, currentUserId, request.commentStatus(), request.recommendStatus());
    }

    @Transactional
    public void changeArticleStatus(Long articleId, UpdateArticleStatusRequest request, Long currentUserId, boolean bossMode) {
        if (request.commentStatus() == null && request.recommendStatus() == null) {
            throw new ApiException("至少提供一个文章状态字段");
        }
        adminArticleRepository.updateArticleStatus(articleId, currentUserId, bossMode, request);
    }

    @Transactional
    public void deleteUserComment(Long commentId, Long currentUserId) {
        if (adminCommentRepository.delete(commentId, false, currentUserId) == 0) {
            throw new ApiException("评论不存在或无权删除");
        }
    }

    @Transactional
    public void deleteBossComment(Long commentId) {
        if (adminCommentRepository.delete(commentId, true, null) == 0) {
            throw new ApiException("评论不存在");
        }
    }

    private void guardAgainstSelfMutation(Long targetUserId, Long currentAdminId) {
        UserProfile admin = userRepository.findById(currentAdminId)
                .orElseThrow(() -> new ApiException("管理员不存在"))
                .toProfile();
        if (targetUserId.equals(admin.id()) && admin.userType() == 0) {
            throw new ApiException("初始化站长账号不允许在后台修改自身核心权限");
        }
    }
}
