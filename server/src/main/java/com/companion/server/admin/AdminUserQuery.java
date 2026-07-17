package com.companion.server.admin;

public record AdminUserQuery(
        Integer page,
        Integer size,
        Boolean userStatus,
        Integer userType,
        Integer userLevel,
        String search
) {
}
