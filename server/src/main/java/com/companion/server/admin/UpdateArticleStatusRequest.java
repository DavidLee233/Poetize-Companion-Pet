package com.companion.server.admin;

public record UpdateArticleStatusRequest(
        Boolean commentStatus,
        Boolean recommendStatus
) {
}
