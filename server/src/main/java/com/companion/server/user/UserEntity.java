package com.companion.server.user;

import java.time.LocalDateTime;

public record UserEntity(
        Long id,
        String username,
        String passwordHash,
        String phoneNumber,
        String email,
        Boolean userStatus,
        Integer gender,
        String avatar,
        String introduction,
        Integer userType,
        Integer userLevel,
        LocalDateTime createTime,
        LocalDateTime updateTime
) {
    public UserProfile toProfile() {
        return new UserProfile(
                id,
                username,
                email,
                phoneNumber,
                gender,
                avatar,
                introduction,
                userType,
                userLevel,
                userStatus,
                createTime
        );
    }
}
