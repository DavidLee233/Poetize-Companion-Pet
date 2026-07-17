package com.companion.server.admin;

public record AdminCommentQuery(
        Integer page,
        Integer size,
        Long source,
        String commentType
) {
}
