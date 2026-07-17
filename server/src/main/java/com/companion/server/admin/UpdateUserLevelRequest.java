package com.companion.server.admin;

import jakarta.validation.constraints.NotNull;

public record UpdateUserLevelRequest(
        @NotNull(message = "用户Id不能为空") Long userId,
        @NotNull(message = "用户等级不能为空") Integer userLevel
) {
}
