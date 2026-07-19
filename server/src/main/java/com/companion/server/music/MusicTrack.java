package com.companion.server.music;

import java.time.LocalDateTime;

public record MusicTrack(
        Long id,
        String title,
        String artist,
        String album,
        String audioUrl,
        String coverUrl,
        String lyrics,
        Integer durationSeconds,
        Integer sortOrder,
        Boolean enabled,
        Long fileSize,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
