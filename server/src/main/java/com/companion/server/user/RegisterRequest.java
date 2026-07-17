package com.companion.server.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空") String username,
        String email,
        String phoneNumber,
        @NotBlank(message = "密码不能为空") @Size(min = 6, message = "密码长度不能少于 6 位") String password,
        @NotBlank(message = "验证码不能为空") String code
) {
}
