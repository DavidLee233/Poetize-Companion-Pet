package com.companion.server.article;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveArticleRequest(
        @NotBlank(message = "文章标题不能为空") String articleTitle,
        @NotBlank(message = "文章内容不能为空") String articleContent,
        String articleCover,
        String videoUrl,
        String viewValue,
        String tips,
        String viewType,
        Boolean commentStatus,
        Boolean recommendStatus,
        @NotNull(message = "文章分类不能为空") Long sortId,
        @NotNull(message = "文章标签不能为空") Long labelId
) {
}
