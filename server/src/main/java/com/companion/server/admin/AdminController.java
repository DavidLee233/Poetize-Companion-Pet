package com.companion.server.admin;

import com.companion.server.api.ApiResponse;
import com.companion.server.article.ArticleDetail;
import com.companion.server.article.ArticleSummary;
import com.companion.server.article.SaveArticleRequest;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireAdmin;
import com.companion.server.category.CategoryService;
import com.companion.server.category.LabelItem;
import com.companion.server.category.SaveLabelRequest;
import com.companion.server.category.SaveSortRequest;
import com.companion.server.category.SortItem;
import com.companion.server.category.SortLabelBundle;
import com.companion.server.common.PageResponse;
import com.companion.server.photo.PhotoWallItem;
import com.companion.server.photo.PhotoWallService;
import com.companion.server.photo.UpdatePhotoAuditRequest;
import com.companion.server.user.LoginRequest;
import com.companion.server.user.UserAuthView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final CategoryService categoryService;
    private final PhotoWallService photoWallService;

    public AdminController(AdminService adminService, CategoryService categoryService, PhotoWallService photoWallService) {
        this.adminService = adminService;
        this.categoryService = categoryService;
        this.photoWallService = photoWallService;
    }

    @PostMapping("/auth/login")
    public ApiResponse<UserAuthView> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(adminService.login(request));
    }

    @RequireAdmin
    @GetMapping("/users")
    public ApiResponse<PageResponse<AdminUserView>> listUsers(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "userStatus", required = false) Boolean userStatus,
            @RequestParam(value = "userType", required = false) Integer userType,
            @RequestParam(value = "userLevel", required = false) Integer userLevel,
            @RequestParam(value = "search", required = false) String search) {
        return ApiResponse.ok(adminService.listUsers(new AdminUserQuery(page, size, userStatus, userType, userLevel, search)));
    }

    @RequireAdmin
    @PutMapping("/users/status")
    public ApiResponse<Void> updateUserStatus(@Valid @RequestBody UpdateUserStatusRequest request) {
        adminService.updateUserStatus(request, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/users/type")
    public ApiResponse<Void> updateUserType(@Valid @RequestBody UpdateUserTypeRequest request) {
        adminService.updateUserType(request, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/users/level")
    public ApiResponse<Void> updateUserLevel(@Valid @RequestBody UpdateUserLevelRequest request) {
        adminService.updateUserLevel(request, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/users/profile")
    public ApiResponse<AdminUserView> updateUserProfile(@Valid @RequestBody AdminUpdateUserProfileRequest request) {
        return ApiResponse.ok(adminService.updateUserProfile(request));
    }

    @RequireAdmin
    @PutMapping("/users/password")
    public ApiResponse<Void> updateUserPassword(@Valid @RequestBody AdminUpdateUserPasswordRequest request) {
        adminService.updateUserPassword(request);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/users/{id}/password/reset")
    public ApiResponse<Void> resetUserPassword(@PathVariable Long id) {
        adminService.resetUserPassword(id);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @GetMapping("/articles/user")
    public ApiResponse<PageResponse<ArticleSummary>> listUserArticles(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "sortId", required = false) Long sortId,
            @RequestParam(value = "labelId", required = false) Long labelId,
            @RequestParam(value = "viewType", required = false) String viewType,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "recommendStatus", required = false) Boolean recommendStatus) {
        return ApiResponse.ok(adminService.listUserArticles(
                new AdminArticleQuery(page, size, null, sortId, labelId, viewType, search, recommendStatus),
                AuthContext.getCurrentUserId()));
    }

    @RequireAdmin
    @GetMapping("/articles/boss")
    public ApiResponse<PageResponse<ArticleSummary>> listBossArticles(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(value = "sortId", required = false) Long sortId,
            @RequestParam(value = "labelId", required = false) Long labelId,
            @RequestParam(value = "viewType", required = false) String viewType,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "recommendStatus", required = false) Boolean recommendStatus) {
        return ApiResponse.ok(adminService.listBossArticles(
                new AdminArticleQuery(page, size, userId, sortId, labelId, viewType, search, recommendStatus),
                AuthContext.getCurrentUserId()));
    }

    @RequireAdmin
    @GetMapping("/comments/user")
    public ApiResponse<PageResponse<AdminCommentView>> listUserComments(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "source", required = false) Long source,
            @RequestParam(value = "commentType", required = false) String commentType) {
        return ApiResponse.ok(adminService.listUserComments(
                new AdminCommentQuery(page, size, source, commentType),
                AuthContext.getCurrentUserId()));
    }

    @RequireAdmin
    @GetMapping("/comments/boss")
    public ApiResponse<PageResponse<AdminCommentView>> listBossComments(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "source", required = false) Long source,
            @RequestParam(value = "commentType", required = false) String commentType) {
        return ApiResponse.ok(adminService.listBossComments(
                new AdminCommentQuery(page, size, source, commentType),
                AuthContext.getCurrentUserId()));
    }

    @RequireAdmin
    @DeleteMapping("/comments/user/{id}")
    public ApiResponse<Void> deleteUserComment(@PathVariable("id") Long id) {
        adminService.deleteUserComment(id, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @RequireAdmin
    @DeleteMapping("/comments/boss/{id}")
    public ApiResponse<Void> deleteBossComment(@PathVariable("id") Long id) {
        adminService.deleteBossComment(id);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @GetMapping("/articles/{id}")
    public ApiResponse<ArticleDetail> getArticleById(@PathVariable("id") Long id) {
        return ApiResponse.ok(adminService.getArticleByIdForUser(id));
    }

    @RequireAdmin
    @PutMapping("/articles/{id}")
    public ApiResponse<ArticleDetail> updateArticle(
            @PathVariable("id") Long id,
            @Valid @RequestBody SaveArticleRequest request) {
        return ApiResponse.ok(adminService.updateArticle(id, request, AuthContext.getCurrentUserId()));
    }

    @RequireAdmin
    @DeleteMapping("/articles/{id}")
    public ApiResponse<Void> deleteArticle(@PathVariable("id") Long id) {
        adminService.deleteArticle(id);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/articles/{id}/status")
    public ApiResponse<Void> changeArticleStatus(@PathVariable("id") Long id, @RequestBody UpdateArticleStatusRequest request) {
        adminService.changeArticleStatus(id, request, AuthContext.getCurrentUserId(), true);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @PutMapping("/articles/{id}/self-status")
    public ApiResponse<Void> changeOwnArticleStatus(@PathVariable("id") Long id, @RequestBody UpdateArticleStatusRequest request) {
        adminService.changeOwnArticleStatus(id, request, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @RequireAdmin
    @GetMapping("/categories/sort-info")
    public ApiResponse<List<SortItem>> getSortInfo() {
        return ApiResponse.ok(categoryService.getSortInfo());
    }

    @RequireAdmin
    @GetMapping("/categories/sorts")
    public ApiResponse<List<SortItem>> listSorts() {
        return ApiResponse.ok(categoryService.listSort());
    }

    @RequireAdmin
    @PostMapping("/categories/sorts")
    public ApiResponse<SortItem> saveSort(@Valid @RequestBody SaveSortRequest request) {
        return ApiResponse.ok(categoryService.saveSort(request));
    }

    @RequireAdmin
    @PutMapping("/categories/sorts/{id}")
    public ApiResponse<SortItem> updateSort(@PathVariable("id") Long id, @Valid @RequestBody SaveSortRequest request) {
        return ApiResponse.ok(categoryService.updateSort(id, request));
    }

    @RequireAdmin
    @DeleteMapping("/categories/sorts/{id}")
    public ApiResponse<Void> deleteSort(@PathVariable("id") Long id) {
        categoryService.deleteSort(id);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @GetMapping("/categories/labels")
    public ApiResponse<List<LabelItem>> listLabels() {
        return ApiResponse.ok(categoryService.listLabel());
    }

    @RequireAdmin
    @PostMapping("/categories/labels")
    public ApiResponse<LabelItem> saveLabel(@Valid @RequestBody SaveLabelRequest request) {
        return ApiResponse.ok(categoryService.saveLabel(request));
    }

    @RequireAdmin
    @PutMapping("/categories/labels/{id}")
    public ApiResponse<LabelItem> updateLabel(@PathVariable("id") Long id, @Valid @RequestBody SaveLabelRequest request) {
        return ApiResponse.ok(categoryService.updateLabel(id, request));
    }

    @RequireAdmin
    @DeleteMapping("/categories/labels/{id}")
    public ApiResponse<Void> deleteLabel(@PathVariable("id") Long id) {
        categoryService.deleteLabel(id);
        return ApiResponse.ok();
    }

    @RequireAdmin
    @GetMapping("/categories/bundle")
    public ApiResponse<SortLabelBundle> listSortAndLabel() {
        return ApiResponse.ok(categoryService.listSortAndLabel());
    }

    @RequireAdmin
    @GetMapping("/photos")
    public ApiResponse<PageResponse<PhotoWallItem>> listPhotos(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "search", required = false) String search) {
        return ApiResponse.ok(photoWallService.listAdmin(page, size, auditStatus, search));
    }

    @RequireAdmin
    @PostMapping(value = "/photos", consumes = "multipart/form-data")
    public ApiResponse<PhotoWallItem> uploadPhoto(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "description", required = false) String description) {
        return ApiResponse.ok(photoWallService.uploadByAdmin(AuthContext.getCurrentUserId(), file, description));
    }

    @RequireAdmin
    @PutMapping("/photos/{id}/audit")
    public ApiResponse<PhotoWallItem> updatePhotoAudit(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdatePhotoAuditRequest request) {
        return ApiResponse.ok(photoWallService.updateAudit(id, request));
    }

    @RequireAdmin
    @DeleteMapping("/photos/{id}")
    public ApiResponse<Void> deletePhoto(@PathVariable("id") Long id) {
        photoWallService.deleteAdminPhoto(id);
        return ApiResponse.ok();
    }
}
