package com.companion.server.article;

import com.companion.server.engagement.ArticleReactionSummary;
import java.time.LocalDateTime;
import java.util.List;

public record ArticleDetail(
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
        String videoUrl,
        String viewType,
        String tips,
        Boolean commentStatus,
        Boolean recommendStatus,
        Integer viewCount,
        Integer likeCount,
        Boolean likedByCurrentUser,
        Integer commentCount,
        List<ArticleReactionSummary> reactionSummary,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
