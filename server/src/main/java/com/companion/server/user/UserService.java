package com.companion.server.user;

import com.companion.server.api.ApiException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class UserService {

    private static final List<String> DEFAULT_AVATARS = List.of(
            "/avatars/default-1.svg", "/avatars/default-2.svg", "/avatars/default-3.svg",
            "/avatars/default-4.svg", "/avatars/default-5.svg", "/avatars/default-6.svg");
    private static final long MAX_AVATAR_SIZE = 5L * 1024 * 1024;
    private static final DateTimeFormatter UPLOAD_MONTH = DateTimeFormatter.ofPattern("yyyyMM");
    private static final String EMAIL_PATTERN = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE_PATTERN = "^1[3-9]\\d{9}$";

    private final UserRepository userRepository;
    private final UserSessionService userSessionService;
    private final VerificationCodeService verificationCodeService;
    private final Path uploadDir;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(
            UserRepository userRepository,
            UserSessionService userSessionService,
            VerificationCodeService verificationCodeService,
            @Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.userRepository = userRepository;
        this.userSessionService = userSessionService;
        this.verificationCodeService = verificationCodeService;
        this.uploadDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public UserAuthView register(RegisterRequest request) {
        validateRegisterRequest(request);
        String username = request.username().trim();
        String email = StringUtils.hasText(request.email()) ? request.email().trim().toLowerCase(Locale.ROOT) : null;
        String phoneNumber = StringUtils.hasText(request.phoneNumber()) ? request.phoneNumber().trim() : null;
        String place = email != null ? email : phoneNumber;
        verificationCodeService.verifyCode(place, "REGISTER", request.code());

        if (userRepository.existsByUsername(username)) {
            throw new ApiException("用户名已被占用");
        }
        if (email != null && userRepository.existsByEmail(email)) {
            throw new ApiException("邮箱已被其他账号绑定");
        }
        if (phoneNumber != null && userRepository.existsByPhone(phoneNumber)) {
            throw new ApiException("手机号已被其他账号绑定");
        }

        Long userId = userRepository.insert(
                username,
                passwordEncoder.encode(request.password()),
                email,
                phoneNumber,
                randomDefaultAvatar());
        UserProfile profile = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User creation failed"))
                .toProfile();
        String token = userSessionService.createSession(userId);
        return new UserAuthView(profile, token);
    }

    @Transactional
    public UserAuthView login(LoginRequest request) {
        UserEntity user = userRepository.findByAccount(request.account())
                .orElseThrow(() -> new ApiException("Invalid account or password"));
        ensureEnabled(user);
        if (!matchesPassword(request.password(), user.passwordHash())) {
            throw new ApiException("Invalid account or password");
        }
        upgradeLegacyPasswordIfNeeded(user, request.password());
        return new UserAuthView(user.toProfile(), userSessionService.createSession(user.id()));
    }

    public UserAuthView adminLogin(LoginRequest request) {
        UserAuthView authView = login(request);
        ensureAdmin(authView.user());
        return authView;
    }

    public UserAuthView loginByCode(CodeLoginRequest request) {
        String place = normalizeLoginPlace(request.place());
        verificationCodeService.verifyCode(place, "LOGIN", request.code());
        UserEntity user = userRepository.findByEmailOrPhone(place)
                .orElseThrow(() -> new ApiException("No account is bound to this email or phone number"));
        ensureEnabled(user);
        return new UserAuthView(user.toProfile(), userSessionService.createSession(user.id()));
    }

    public void logout(String token) {
        userSessionService.revoke(token);
    }

    public UserProfile me(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found"))
                .toProfile();
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        String place = normalizeLoginPlace(request.place());
        verificationCodeService.verifyCode(place, "RESET_PASSWORD", request.code());
        UserEntity user = userRepository.findByEmailOrPhone(place)
                .orElseThrow(() -> new ApiException("No account is bound to this email or phone number"));
        ensureEnabled(user);
        userRepository.updatePassword(user.id(), passwordEncoder.encode(request.newPassword()));
        userSessionService.revokeAll(user.id());
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("用户不存在"));
        ensureEnabled(user);
        if (!matchesPassword(request.currentPassword(), user.passwordHash())) {
            throw new ApiException("当前密码不正确");
        }
        if (matchesPassword(request.newPassword(), user.passwordHash())) {
            throw new ApiException("新密码不能与当前密码相同");
        }
        updatePasswordAndRevokeSessions(user.id(), request.newPassword());
    }

    @Transactional
    public void updatePasswordAsAdmin(Long userId, String newPassword) {
        userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("用户不存在"));
        if (!StringUtils.hasText(newPassword) || newPassword.length() < 6 || newPassword.length() > 72) {
            throw new ApiException("新密码长度必须为 6-72 位");
        }
        updatePasswordAndRevokeSessions(userId, newPassword);
    }

    private void updatePasswordAndRevokeSessions(Long userId, String newPassword) {
        userRepository.updatePassword(userId, passwordEncoder.encode(newPassword));
        userSessionService.revokeAll(userId);
    }

    @Transactional
    public UserProfile updateProfile(Long userId, UpdateProfileRequest request) {
        UserEntity current = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("User not found"));
        String username = StringUtils.hasText(request.username()) ? request.username().trim() : current.username();
        String email = request.email() == null ? current.email() : normalizeContact(request.email());
        String phoneNumber = request.phoneNumber() == null ? current.phoneNumber() : normalizeContact(request.phoneNumber());
        validateIdentity(userId, username, email, phoneNumber);
        userRepository.updateProfile(
                userId,
                username,
                email,
                phoneNumber,
                request.gender() == null ? current.gender() : request.gender(),
                StringUtils.hasText(request.avatar()) ? request.avatar() : current.avatar(),
                request.introduction() == null ? current.introduction() : request.introduction());
        return me(userId);
    }

    @Transactional
    public UserProfile updateAvatar(Long userId, MultipartFile file) {
        UserEntity current = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("用户不存在"));
        if (file == null || file.isEmpty()) {
            throw new ApiException("请先选择头像图片");
        }
        if (file.getSize() > MAX_AVATAR_SIZE) {
            throw new ApiException("头像图片不能超过 5MB");
        }
        String extension = switch (String.valueOf(file.getContentType()).toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> throw new ApiException("仅支持 JPG、PNG、WebP 或 GIF 图片");
        };
        Path directory = uploadDir.resolve("avatars").resolve(LocalDateTime.now().format(UPLOAD_MONTH)).normalize();
        Path target = directory.resolve(UUID.randomUUID() + extension).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new ApiException("头像上传路径非法");
        }
        try {
            Files.createDirectories(directory);
            file.transferTo(target);
        } catch (IOException exception) {
            throw new ApiException("头像保存失败，请稍后重试");
        }

        String avatarUrl = "/uploads/" + uploadDir.relativize(target).toString().replace('\\', '/');
        userRepository.updateProfile(userId, current.username(), current.email(), current.phoneNumber(),
                current.gender(), avatarUrl, current.introduction());
        deleteOldUploadedAvatar(current.avatar());
        return me(userId);
    }

    private String randomDefaultAvatar() {
        return DEFAULT_AVATARS.get(ThreadLocalRandom.current().nextInt(DEFAULT_AVATARS.size()));
    }

    private void deleteOldUploadedAvatar(String avatarUrl) {
        if (!StringUtils.hasText(avatarUrl) || !avatarUrl.startsWith("/uploads/avatars/")) return;
        Path target = uploadDir.resolve(avatarUrl.substring("/uploads/".length())).normalize();
        if (!target.startsWith(uploadDir)) return;
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }

    @Transactional
    public UserProfile updateIdentity(Long userId, String username, String email, String phoneNumber) {
        UserEntity current = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException("用户不存在"));
        String normalizedUsername = StringUtils.hasText(username) ? username.trim() : current.username();
        String normalizedEmail = email == null ? current.email() : normalizeContact(email);
        String normalizedPhone = phoneNumber == null ? current.phoneNumber() : normalizeContact(phoneNumber);
        validateIdentity(userId, normalizedUsername, normalizedEmail, normalizedPhone);
        userRepository.updateProfile(
                userId,
                normalizedUsername,
                normalizedEmail,
                normalizedPhone,
                current.gender(),
                current.avatar(),
                current.introduction());
        return me(userId);
    }

    public List<UserProfile> searchByUsername(String username) {
        return userRepository.searchByUsername(username);
    }

    public void ensureAdmin(UserProfile userProfile) {
        if (userProfile == null || (userProfile.userType() != 0 && userProfile.userType() != 1)) {
            throw new ApiException("Admin permission required");
        }
    }

    private void validateRegisterRequest(RegisterRequest request) {
        boolean hasEmail = StringUtils.hasText(request.email());
        boolean hasPhone = StringUtils.hasText(request.phoneNumber());
        if (hasEmail == hasPhone) {
            throw new ApiException("Exactly one of email or phone number is required");
        }
        if (request.username().matches("\\d{11}") || request.username().contains("@")) {
            throw new ApiException("Invalid username format");
        }
    }

    private void validateIdentity(Long userId, String username, String email, String phoneNumber) {
        if (!StringUtils.hasText(username) || username.length() < 2 || username.length() > 32) {
            throw new ApiException("用户名长度必须为 2-32 个字符");
        }
        if (username.matches("\\d{11}") || username.contains("@")) {
            throw new ApiException("用户名不能使用手机号或邮箱格式");
        }
        if (!StringUtils.hasText(email) && !StringUtils.hasText(phoneNumber)) {
            throw new ApiException("邮箱和手机号至少保留一项");
        }
        if (StringUtils.hasText(email) && !email.matches(EMAIL_PATTERN)) {
            throw new ApiException("邮箱格式不正确");
        }
        if (StringUtils.hasText(phoneNumber) && !phoneNumber.matches(PHONE_PATTERN)) {
            throw new ApiException("手机号格式不正确");
        }
        if (userRepository.existsByUsernameExcludingId(username, userId)) {
            throw new ApiException("用户名已被占用");
        }
        if (StringUtils.hasText(email) && userRepository.existsByEmailExcludingId(email, userId)) {
            throw new ApiException("邮箱已被其他账号绑定");
        }
        if (StringUtils.hasText(phoneNumber) && userRepository.existsByPhoneExcludingId(phoneNumber, userId)) {
            throw new ApiException("手机号已被其他账号绑定");
        }
    }

    private String normalizeContact(String value) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        return normalized.contains("@") ? normalized.toLowerCase(Locale.ROOT) : normalized;
    }

    private String normalizeLoginPlace(String value) {
        if (!StringUtils.hasText(value)) throw new ApiException("邮箱或手机号不能为空");
        String normalized = value.trim();
        return normalized.contains("@") ? normalized.toLowerCase(Locale.ROOT) : normalized;
    }

    private void ensureEnabled(UserEntity user) {
        if (!Boolean.TRUE.equals(user.userStatus())) {
            throw new ApiException("Account is disabled");
        }
    }

    private boolean matchesPassword(String rawPassword, String storedPasswordHash) {
        if (!StringUtils.hasText(storedPasswordHash)) {
            return false;
        }
        if (isLegacyMd5(storedPasswordHash)) {
            return storedPasswordHash.equalsIgnoreCase(md5Hex(rawPassword));
        }
        return passwordEncoder.matches(rawPassword, storedPasswordHash);
    }

    private void upgradeLegacyPasswordIfNeeded(UserEntity user, String rawPassword) {
        if (isLegacyMd5(user.passwordHash())) {
            userRepository.updatePassword(user.id(), passwordEncoder.encode(rawPassword));
        }
    }

    private boolean isLegacyMd5(String storedPasswordHash) {
        return storedPasswordHash != null && storedPasswordHash.matches("^[a-fA-F0-9]{32}$");
    }

    private String md5Hex(String rawPassword) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] hash = digest.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                builder.append(String.format(Locale.ROOT, "%02x", value));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("MD5 algorithm unavailable", exception);
        }
    }
}
