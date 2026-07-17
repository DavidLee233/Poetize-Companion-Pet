package com.companion.server.user;

import jakarta.validation.constraints.NotBlank;

public record SendCodeRequest(
        @NotBlank(message = "发送目标不能为空") String place,
        @NotBlank(message = "验证码类型不能为空") String type,
        @NotBlank(message = "验证码场景不能为空") String scene
) {
}
