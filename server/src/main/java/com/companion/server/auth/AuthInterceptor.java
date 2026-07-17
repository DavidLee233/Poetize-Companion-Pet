package com.companion.server.auth;

import com.companion.server.api.ApiException;
import com.companion.server.user.UserProfile;
import com.companion.server.user.UserSessionService;
import com.companion.server.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final UserSessionService userSessionService;
    private final UserService userService;

    public AuthInterceptor(UserSessionService userSessionService, UserService userService) {
        this.userSessionService = userSessionService;
        this.userService = userService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }

        boolean requireLogin = method.hasMethodAnnotation(RequireLogin.class)
                || method.getBeanType().isAnnotationPresent(RequireLogin.class);
        boolean requireAdmin = method.hasMethodAnnotation(RequireAdmin.class)
                || method.getBeanType().isAnnotationPresent(RequireAdmin.class);

        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            UserProfile profile = userSessionService.getUserByToken(token);
            if (profile != null) {
                AuthContext.setCurrentUser(profile);
            }
        }

        if (requireLogin && AuthContext.getCurrentUser() == null) {
            throw new ApiException("未登录或登录已过期");
        }
        if (requireAdmin) {
            if (AuthContext.getCurrentUser() == null) {
                throw new ApiException("未登录或登录已过期");
            }
            userService.ensureAdmin(AuthContext.getCurrentUser());
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }
}
