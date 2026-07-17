package com.companion.server.admin;

public record AdminArticleQuery(
        Integer page,
        Integer size,
        Long userId,
        Long sortId,
        Long labelId,
        String viewType,
        String search,
        Boolean recommendStatus
) {
}
