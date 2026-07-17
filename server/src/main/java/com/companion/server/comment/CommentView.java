package com.companion.server.comment;

import java.time.LocalDateTime;
import java.util.List;

public record CommentView(
        Long id,
        Long source,
        String type,
        Long parentCommentId,
        Long floorCommentId,
        Long userId,
        String username,
        String avatar,
        Long parentUserId,
        String parentUsername,
        String commentContent,
        String commentInfo,
        Integer likeCount,
        Boolean likedByCurrentUser,
        LocalDateTime createTime,
        List<CommentView> childComments
) {
}
