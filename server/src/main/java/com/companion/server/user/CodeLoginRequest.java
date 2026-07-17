package com.companion.server.user;

import jakarta.validation.constraints.NotBlank;

public record CodeLoginRequest(
        @NotBlank(message = "邮箱或手机号不能为空") String place,
        @NotBlank(message = "验证码不能为空") String code
) {
}
