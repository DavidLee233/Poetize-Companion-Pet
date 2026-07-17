package com.companion.server.admin;

import jakarta.validation.constraints.NotNull;

public record AdminUpdateUserProfileRequest(
        @NotNull(message = "用户 ID 不能为空") Long userId,
        String username,
        String email,
        String phoneNumber
) {
}
