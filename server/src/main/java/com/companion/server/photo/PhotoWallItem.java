package com.companion.server.photo;

import java.time.LocalDateTime;

public record PhotoWallItem(
        Long id,
        Long userId,
        String username,
        String photoName,
        String photoUrl,
        String photoDescription,
        String auditStatus,
        Boolean visibleStatus,
        Long fileSize,
        Integer likeCount,
        Boolean likedByCurrentUser,
        Integer commentCount,
        LocalDateTime createTime,
        boolean ownedByCurrentUser) {
}
