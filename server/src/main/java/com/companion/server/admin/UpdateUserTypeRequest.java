package com.companion.server.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateUserTypeRequest(
        @NotNull(message = "用户Id不能为空") Long userId,
        @NotNull(message = "用户类型不能为空") Integer userType
) {
}
