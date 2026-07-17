package com.companion.server.auth;

import com.companion.server.user.UserProfile;

public final class AuthContext {

    private static final ThreadLocal<UserProfile> CURRENT_USER = new ThreadLocal<>();

    private AuthContext() {
    }

    public static void setCurrentUser(UserProfile userProfile) {
        CURRENT_USER.set(userProfile);
    }

    public static UserProfile getCurrentUser() {
        return CURRENT_USER.get();
    }

    public static Long getCurrentUserId() {
        UserProfile profile = getCurrentUser();
        return profile == null ? null : profile.id();
    }

    public static void clear() {
        CURRENT_USER.remove();
    }
}
