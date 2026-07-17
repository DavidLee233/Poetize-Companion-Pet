package com.companion.server.article;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import com.companion.server.common.PageResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ArticleSummary>> list(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestParam(value = "sortId", required = false) Long sortId,
            @RequestParam(value = "labelId", required = false) Long labelId,
            @RequestParam(value = "recommendOnly", required = false) Boolean recommendOnly,
            @RequestParam(value = "search", required = false) String search) {
        return ApiResponse.ok(articleService.list(new ArticleQuery(page, size, sortId, labelId, recommendOnly, search)));
    }

    @GetMapping("/group-by-sort")
    public ApiResponse<Map<Long, List<ArticleSummary>>> listBySort() {
        return ApiResponse.ok(articleService.listBySort());
    }

    @GetMapping("/{id}")
    public ApiResponse<ArticleDetail> detail(@PathVariable("id") Long id) {
        return ApiResponse.ok(articleService.getById(id, true, AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PostMapping
    public ApiResponse<ArticleDetail> create(@Valid @RequestBody SaveArticleRequest request) {
        return ApiResponse.ok(articleService.create(AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @PutMapping("/{id}")
    public ApiResponse<ArticleDetail> update(@PathVariable("id") Long id, @Valid @RequestBody SaveArticleRequest request) {
        return ApiResponse.ok(articleService.update(id, AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        articleService.delete(id, AuthContext.getCurrentUserId());
        return ApiResponse.ok();
    }
}
