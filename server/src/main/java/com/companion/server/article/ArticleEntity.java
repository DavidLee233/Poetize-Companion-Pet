package com.companion.server.article;

import java.time.LocalDateTime;

public record ArticleEntity(
        Long id,
        Long userId,
        Long sortId,
        Long labelId,
        String articleCover,
        String articleTitle,
        String articleContent,
        String videoUrl,
        String viewValue,
        String tips,
        String viewType,
        Integer viewCount,
        Integer likeCount,
        Boolean commentStatus,
        Boolean recommendStatus,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
