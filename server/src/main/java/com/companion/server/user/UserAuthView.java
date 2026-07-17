package com.companion.server.user;

public record UserAuthView(
        UserProfile user,
        String accessToken
) {
}
