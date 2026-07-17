package com.companion.server.engagement;

public record ToggleLikeResponse(
        boolean liked,
        int likeCount
) {
}
