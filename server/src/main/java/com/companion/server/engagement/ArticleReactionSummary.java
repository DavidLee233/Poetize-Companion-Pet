package com.companion.server.engagement;

public record ArticleReactionSummary(
        String reactionType,
        int count,
        boolean reactedByCurrentUser
) {
}
