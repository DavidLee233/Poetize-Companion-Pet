package com.companion.server.article;

public record ArticleQuery(
        Integer page,
        Integer size,
        Long sortId,
        Long labelId,
        Boolean recommendOnly,
        String search
) {
}
