package com.companion.server.user;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.companion.server.api.ApiException;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserServiceTest {

    private UserRepository userRepository;
    private UserSessionService userSessionService;
    private UserService userService;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        userSessionService = mock(UserSessionService.class);
        userService = new UserService(
                userRepository,
                userSessionService,
                mock(VerificationCodeService.class),
                "./target/test-uploads");
    }

    @Test
    void changesOwnPasswordAfterCheckingCurrentPasswordAndRevokesSessions() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L, encoder.encode("old-pass"))));

        userService.changePassword(7L, new ChangePasswordRequest("old-pass", "new-pass"));

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userRepository).updatePassword(org.mockito.ArgumentMatchers.eq(7L), hash.capture());
        assertTrue(encoder.matches("new-pass", hash.getValue()));
        verify(userSessionService).revokeAll(7L);
    }

    @Test
    void rejectsWrongCurrentPasswordWithoutChangingAnything() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L, encoder.encode("old-pass"))));

        assertThrows(ApiException.class,
                () -> userService.changePassword(7L, new ChangePasswordRequest("wrong-pass", "new-pass")));

        verify(userRepository, never()).updatePassword(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyString());
        verify(userSessionService, never()).revokeAll(org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void adminPasswordUpdateUsesBcryptAndRevokesSessions() {
        when(userRepository.findById(8L)).thenReturn(Optional.of(user(8L, encoder.encode("old-pass"))));

        userService.updatePasswordAsAdmin(8L, "123456");

        ArgumentCaptor<String> hash = ArgumentCaptor.forClass(String.class);
        verify(userRepository).updatePassword(org.mockito.ArgumentMatchers.eq(8L), hash.capture());
        assertTrue(encoder.matches("123456", hash.getValue()));
        verify(userSessionService).revokeAll(8L);
    }

    private UserEntity user(Long id, String passwordHash) {
        LocalDateTime now = LocalDateTime.now();
        return new UserEntity(id, "tester", passwordHash, "13800138000", null, true,
                0, null, null, 0, 1, now, now);
    }
}
