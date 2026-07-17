package com.companion.server.user;

import java.time.LocalDateTime;

public record UserProfile(
        Long id,
        String username,
        String email,
        String phoneNumber,
        Integer gender,
        String avatar,
        String introduction,
        Integer userType,
        Integer userLevel,
        Boolean userStatus,
        LocalDateTime createTime
) {
}
