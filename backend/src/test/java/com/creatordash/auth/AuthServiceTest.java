package com.creatordash.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.creatordash.auth.dto.AuthResponse;
import com.creatordash.auth.dto.LoginRequest;
import com.creatordash.auth.dto.RegisterRequest;
import com.creatordash.common.exception.ConflictException;
import com.creatordash.common.exception.UnauthorizedException;
import com.creatordash.config.JwtProperties;
import com.creatordash.security.JwtService;
import com.creatordash.user.User;
import com.creatordash.user.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties("unused", Duration.ofMinutes(15), Duration.ofDays(14));
        authService = new AuthService(userRepository, refreshTokenRepository,
                passwordEncoder, jwtService, properties);
    }

    @Test
    @DisplayName("registration hashes the password and issues both tokens")
    void registerSuccess() {
        when(userRepository.existsByEmailIgnoreCase("dan@example.com")).thenReturn(false);
        when(passwordEncoder.encode("secret-password")).thenReturn("$2a$hash");
        when(jwtService.generateAccessToken(any(), anyString())).thenReturn("access-token");

        AuthResponse response = authService.register(
                new RegisterRequest("Dan@Example.com ", "secret-password", "Dan", null));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("dan@example.com");
        verify(userRepository).save(any(User.class));
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    @DisplayName("registering an existing email is rejected with a conflict")
    void registerDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("dan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("dan@example.com", "secret-password", "Dan", null)))
                .isInstanceOf(ConflictException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("login with a wrong password fails without revealing which field was wrong")
    void loginWrongPassword() {
        User user = new User("dan@example.com", "$2a$hash", "Dan");
        when(userRepository.findByEmailIgnoreCase("dan@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$2a$hash")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new LoginRequest("dan@example.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    @DisplayName("login with an unknown email fails with the same message as a wrong password")
    void loginUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("ghost@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("ghost@example.com", "whatever")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("Invalid email or password");
    }

    @Test
    @DisplayName("a revoked refresh token cannot be used again")
    void refreshRevokedToken() {
        RefreshToken stored = new RefreshToken(UUID.randomUUID(), AuthService.hash("token-value"),
                Instant.now().plus(Duration.ofDays(1)));
        stored.revoke();
        when(refreshTokenRepository.findByTokenHash(AuthService.hash("token-value")))
                .thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh("token-value"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("an expired refresh token is rejected")
    void refreshExpiredToken() {
        RefreshToken stored = new RefreshToken(UUID.randomUUID(), AuthService.hash("token-value"),
                Instant.now().minusSeconds(60));
        when(refreshTokenRepository.findByTokenHash(AuthService.hash("token-value")))
                .thenReturn(Optional.of(stored));

        assertThatThrownBy(() -> authService.refresh("token-value"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("logout revokes the presented refresh token")
    void logoutRevokes() {
        RefreshToken stored = new RefreshToken(UUID.randomUUID(), AuthService.hash("token-value"),
                Instant.now().plus(Duration.ofDays(1)));
        when(refreshTokenRepository.findByTokenHash(AuthService.hash("token-value")))
                .thenReturn(Optional.of(stored));

        authService.logout("token-value");

        assertThat(stored.isRevoked()).isTrue();
    }
}
