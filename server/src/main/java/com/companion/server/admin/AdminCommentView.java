package com.companion.server.admin;

import java.time.LocalDateTime;

public record AdminCommentView(
        Long id,
        Long source,
        String sourceTitle,
        String type,
        Long userId,
        String username,
        Long parentUserId,
        String parentUsername,
        String commentContent,
        String commentInfo,
        Long floorCommentId,
        LocalDateTime createTime
) {
}
