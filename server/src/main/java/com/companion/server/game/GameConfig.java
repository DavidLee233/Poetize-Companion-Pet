package com.companion.server.game;

public record GameConfig(
        String gameCode,
        String displayName,
        String description,
        boolean enabled,
        int gravity,
        int jumpStrength,
        int obstacleSpeed,
        int gapSize) {
}
