package com.companion.server.admin;

import java.time.LocalDateTime;

public record AdminUserView(
        Long id,
        String username,
        String email,
        String phoneNumber,
        Boolean userStatus,
        Integer gender,
        String avatar,
        String introduction,
        Integer userType,
        Integer userLevel,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
}
