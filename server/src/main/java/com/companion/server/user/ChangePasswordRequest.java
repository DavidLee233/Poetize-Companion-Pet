package com.companion.server.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(
        @NotBlank(message = "当前密码不能为空")
        @Size(max = 72, message = "当前密码长度不能超过 72 位") String currentPassword,
        @NotBlank(message = "新密码不能为空")
        @Size(min = 6, max = 72, message = "新密码长度必须为 6-72 位") String newPassword
) {
}
