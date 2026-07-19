package com.companion.server.admin;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AdminUpdateUserPasswordRequest(
        @NotNull(message = "用户 ID 不能为空") Long userId,
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 72, message = "新密码长度必须为 6-72 位") String newPassword
) {
}
