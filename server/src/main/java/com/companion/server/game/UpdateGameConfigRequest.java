package com.companion.server.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateGameConfigRequest(
        @NotBlank(message = "游戏名称不能为空") @Size(max = 64, message = "游戏名称不能超过 64 个字符") String displayName,
        @Size(max = 255, message = "游戏说明不能超过 255 个字符") String description,
        boolean enabled,
        @Min(10) @Max(100) int gravity,
        @Min(30) @Max(160) int jumpStrength,
        @Min(1) @Max(10) int obstacleSpeed,
        @Min(100) @Max(260) int gapSize) {
}
