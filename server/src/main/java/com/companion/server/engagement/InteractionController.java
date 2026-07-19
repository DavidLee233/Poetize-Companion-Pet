package com.companion.server.engagement;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app")
public class InteractionController {

    private final InteractionService interactionService;

    public InteractionController(InteractionService interactionService) {
        this.interactionService = interactionService;
    }

    @RequireLogin
    @PostMapping("/articles/{id}/like")
    public ApiResponse<ToggleLikeResponse> toggleArticleLike(@PathVariable("id") Long id) {
        return ApiResponse.ok(interactionService.toggleArticleLike(id, AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PostMapping("/photos/{id}/like")
    public ApiResponse<ToggleLikeResponse> togglePhotoLike(@PathVariable("id") Long id) {
        return ApiResponse.ok(interactionService.togglePhotoLike(id, AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PostMapping("/articles/{id}/reactions")
    public ApiResponse<List<ArticleReactionSummary>> toggleArticleReaction(
            @PathVariable("id") Long id,
            @Valid @RequestBody ArticleReactionRequest request) {
        return ApiResponse.ok(interactionService.toggleArticleReaction(id, AuthContext.getCurrentUserId(), request.reactionType()));
    }

    @RequireLogin
    @PostMapping("/comments/{id}/like")
    public ApiResponse<ToggleLikeResponse> toggleCommentLike(@PathVariable("id") Long id) {
        return ApiResponse.ok(interactionService.toggleCommentLike(id, AuthContext.getCurrentUserId()));
    }
}
