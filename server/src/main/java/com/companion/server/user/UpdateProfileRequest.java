package com.companion.server.user;

public record UpdateProfileRequest(
        String username,
        String email,
        String phoneNumber,
        Integer gender,
        String avatar,
        String introduction
) {
}
