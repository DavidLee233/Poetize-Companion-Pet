package com.companion.server.article;

import java.time.LocalDateTime;

public record ArticleSummary(
        Long id,
        Long userId,
        String username,
        Long sortId,
        String sortName,
        Long labelId,
        String labelName,
        String articleCover,
        String articleTitle,
        String articleContent,
        Boolean commentStatus,
        Boolean recommendStatus,
        Integer viewCount,
        Integer commentCount,
        Boolean hasVideo,
        LocalDateTime createTime
) {
}
