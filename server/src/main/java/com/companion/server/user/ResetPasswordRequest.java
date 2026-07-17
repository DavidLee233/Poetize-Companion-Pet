package com.companion.server.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
        @NotBlank(message = "邮箱或手机号不能为空") String place,
        @NotBlank(message = "验证码不能为空") String code,
        @NotBlank(message = "新密码不能为空") @Size(min = 6, message = "密码长度不能少于6位") String newPassword
) {
}
