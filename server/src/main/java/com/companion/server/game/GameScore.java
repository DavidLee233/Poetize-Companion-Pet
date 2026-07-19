package com.companion.server.game;

import java.time.LocalDateTime;

public record GameScore(
        Long id,
        Long userId,
        String username,
        String gameCode,
        int score,
        int durationSeconds,
        LocalDateTime createTime) {
}
