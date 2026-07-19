package com.companion.server.oauth;

import com.companion.server.api.ApiException;
import java.util.Locale;

public enum OAuthProvider {
    GITHUB("GitHub", "https://github.com/login/oauth/authorize", "https://github.com/login/oauth/access_token", "https://api.github.com/user", "read:user user:email"),
    GITEE("Gitee", "https://gitee.com/oauth/authorize", "https://gitee.com/oauth/token", "https://gitee.com/api/v5/user", "user_info emails"),
    GOOGLE("Google", "https://accounts.google.com/o/oauth2/v2/auth", "https://oauth2.googleapis.com/token", "https://openidconnect.googleapis.com/v1/userinfo", "openid profile email"),
    LINUX_DO("Linux.Do", "https://connect.linux.do/oauth2/authorize", "https://connect.linux.do/oauth2/token", "https://connect.linux.do/api/user", "");

    private final String displayName;
    private final String authorizeUrl;
    private final String tokenUrl;
    private final String userInfoUrl;
    private final String scope;

    OAuthProvider(String displayName, String authorizeUrl, String tokenUrl, String userInfoUrl, String scope) {
        this.displayName = displayName;
        this.authorizeUrl = authorizeUrl;
        this.tokenUrl = tokenUrl;
        this.userInfoUrl = userInfoUrl;
        this.scope = scope;
    }

    public static OAuthProvider parse(String value) {
        try {
            return valueOf(value == null ? "" : value.trim().toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_'));
        } catch (IllegalArgumentException exception) {
            throw new ApiException("不支持的第三方登录平台");
        }
    }

    public String displayName() { return displayName; }
    public String authorizeUrl() { return authorizeUrl; }
    public String tokenUrl() { return tokenUrl; }
    public String userInfoUrl() { return userInfoUrl; }
    public String scope() { return scope; }
}
