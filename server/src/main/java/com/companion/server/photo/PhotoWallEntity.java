package com.companion.server.photo;

import java.time.LocalDateTime;

public record PhotoWallEntity(
        Long id,
        Long userId,
        String username,
        String photoName,
        String photoUrl,
        String photoDescription,
        String auditStatus,
        Boolean visibleStatus,
        Long fileSize,
        LocalDateTime createTime,
        LocalDateTime updateTime) {
}
