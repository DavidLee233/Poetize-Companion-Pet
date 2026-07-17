package com.companion.server.comment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SaveCommentRequest(
        @NotNull(message = "评论来源标识不能为空") Long source,
        @NotBlank(message = "评论来源类型不能为空") String type,
        Long parentCommentId,
        Long parentUserId,
        Long floorCommentId,
        @NotBlank(message = "评论内容不能为空") String commentContent,
        String commentInfo
) {
}
