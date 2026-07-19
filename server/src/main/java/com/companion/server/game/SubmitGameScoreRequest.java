package com.companion.server.game;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record SubmitGameScoreRequest(
        @NotBlank(message = "游戏编码不能为空") String gameCode,
        @Min(value = 0, message = "成绩不能小于 0") @Max(value = 9999, message = "成绩不能超过 9999") int score,
        @Min(value = 1, message = "游戏时长至少为 1 秒") @Max(value = 3600, message = "游戏时长不能超过 1 小时") int durationSeconds) {
}
