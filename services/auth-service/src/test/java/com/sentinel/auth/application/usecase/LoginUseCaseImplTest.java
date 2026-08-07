package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.AuthTokens;
import com.sentinel.auth.application.port.out.IssuedToken;
import com.sentinel.auth.application.port.out.PasswordHasherPort;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.TokenIssuerPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.InvalidCredentialsException;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-08-02T12:00:00Z");

    @Mock
    private UserRepositoryPort userRepository;
    @Mock
    private PasswordHasherPort passwordHasher;
    @Mock
    private TokenIssuerPort tokenIssuer;
    @Mock
    private RefreshTokenRepositoryPort refreshTokenRepository;

    private LoginUseCaseImpl loginUseCase;
    private User activeUser;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        AuthTokenFactory authTokenFactory = new AuthTokenFactory(
                tokenIssuer, refreshTokenRepository, Duration.ofDays(7), clock);
        loginUseCase = new LoginUseCaseImpl(userRepository, passwordHasher, authTokenFactory);
        activeUser = new User(UUID.randomUUID(), "admin@sentinel.local", "hashed", Role.ADMIN, true, NOW,
                UUID.randomUUID());
    }

    @Test
    void issuesTokensWhenCredentialsAreValid() {
        when(userRepository.findByEmail(activeUser.email())).thenReturn(Optional.of(activeUser));
        when(passwordHasher.matches("correct-password", activeUser.passwordHash())).thenReturn(true);
        when(tokenIssuer.issueAccessToken(activeUser))
                .thenReturn(new IssuedToken("jwt-token", NOW.plus(Duration.ofMinutes(15))));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthTokens tokens = loginUseCase.login(activeUser.email(), "correct-password");

        assertThat(tokens.accessToken()).isEqualTo("jwt-token");
        assertThat(tokens.refreshToken()).isNotBlank();
        assertThat(tokens.expiresInSeconds()).isEqualTo(Duration.ofMinutes(15).getSeconds());
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void rejectsWrongPassword() {
        when(userRepository.findByEmail(activeUser.email())).thenReturn(Optional.of(activeUser));
        when(passwordHasher.matches("wrong-password", activeUser.passwordHash())).thenReturn(false);

        assertThatThrownBy(() -> loginUseCase.login(activeUser.email(), "wrong-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void rejectsUnknownEmail() {
        when(userRepository.findByEmail("ghost@sentinel.local")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginUseCase.login("ghost@sentinel.local", "any-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void rejectsInactiveUserEvenWithCorrectPassword() {
        User inactiveUser = new User(UUID.randomUUID(), "inactive@sentinel.local", "hashed", Role.OPERADOR, false, NOW,
                UUID.randomUUID());
        when(userRepository.findByEmail(inactiveUser.email())).thenReturn(Optional.of(inactiveUser));

        assertThatThrownBy(() -> loginUseCase.login(inactiveUser.email(), "correct-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }
}
