package com.companion.server.comment;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import com.companion.server.common.PageResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @RequireLogin
    @PostMapping
    public ApiResponse<CommentView> create(@Valid @RequestBody SaveCommentRequest request) {
        return ApiResponse.ok(commentService.create(AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        commentService.delete(id, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }

    @GetMapping("/count")
    public ApiResponse<Integer> count(@RequestParam("source") Long source, @RequestParam("type") String type) {
        return ApiResponse.ok(commentService.count(source, type));
    }

    @GetMapping
    public ApiResponse<PageResponse<CommentView>> list(
            @RequestParam("source") Long source,
            @RequestParam("type") String type,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return ApiResponse.ok(commentService.list(source, type, page, size, AuthContext.getCurrentUserId()));
    }
}
