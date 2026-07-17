package com.companion.server.engagement;

import jakarta.validation.constraints.NotBlank;

public record ArticleReactionRequest(
        @NotBlank(message = "表情类型不能为空") String reactionType
) {
}
