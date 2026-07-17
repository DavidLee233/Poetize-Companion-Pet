package com.companion.server.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @NotNull(message = "用户Id不能为空") Long userId,
        @NotNull(message = "状态不能为空") Boolean enabled
) {
}
