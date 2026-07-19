package com.companion.server.user;

import com.companion.server.api.ApiResponse;
import com.companion.server.auth.AuthContext;
import com.companion.server.auth.RequireLogin;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.util.StringUtils;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/app/auth")
public class UserController {

    private final UserService userService;
    private final VerificationCodeService verificationCodeService;

    public UserController(UserService userService, VerificationCodeService verificationCodeService) {
        this.userService = userService;
        this.verificationCodeService = verificationCodeService;
    }

    @PostMapping("/send-code")
    public ApiResponse<CodeDeliveryResult> sendCode(@Valid @RequestBody SendCodeRequest request) {
        return ApiResponse.ok(verificationCodeService.sendCode(request));
    }

    @PostMapping("/register")
    public ApiResponse<UserAuthView> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(userService.register(request));
    }

    @PostMapping("/login/password")
    public ApiResponse<UserAuthView> loginByPassword(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(userService.login(request));
    }

    @PostMapping("/login/code")
    public ApiResponse<UserAuthView> loginByCode(@Valid @RequestBody CodeLoginRequest request) {
        return ApiResponse.ok(userService.loginByCode(request));
    }

    @PostMapping("/password/reset")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request);
        return ApiResponse.ok();
    }

    @RequireLogin
    @PutMapping("/password")
    public ApiResponse<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(AuthContext.getCurrentUserId(), request);
        return ApiResponse.ok();
    }

    @RequireLogin
    @PostMapping("/logout")
    public ApiResponse<Void> logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        if (StringUtils.hasText(authorization) && authorization.startsWith("Bearer ")) {
            userService.logout(authorization.substring(7));
        }
        return ApiResponse.ok();
    }

    @RequireLogin
    @GetMapping("/me")
    public ApiResponse<UserProfile> me() {
        return ApiResponse.ok(userService.me(AuthContext.getCurrentUserId()));
    }

    @RequireLogin
    @PutMapping("/profile")
    public ApiResponse<UserProfile> updateProfile(@RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(userService.updateProfile(AuthContext.getCurrentUserId(), request));
    }

    @RequireLogin
    @PostMapping(value = "/profile/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<UserProfile> updateAvatar(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok(userService.updateAvatar(AuthContext.getCurrentUserId(), file));
    }

    @RequireLogin
    @GetMapping("/search")
    public ApiResponse<List<UserProfile>> searchByUsername(@RequestParam("username") String username) {
        return ApiResponse.ok(userService.searchByUsername(username));
    }
}
