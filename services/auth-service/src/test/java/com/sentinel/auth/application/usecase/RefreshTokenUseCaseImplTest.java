package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.AuthTokens;
import com.sentinel.auth.application.port.out.IssuedToken;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.TokenIssuerPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.InvalidRefreshTokenException;
import com.sentinel.auth.domain.exception.RefreshTokenExpiredException;
import com.sentinel.auth.domain.exception.RefreshTokenRevokedException;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-08-02T12:00:00Z");
    private static final String RAW_TOKEN = "raw-refresh-token";

    @Mock
    private RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock
    private UserRepositoryPort userRepository;
    @Mock
    private TokenIssuerPort tokenIssuer;

    private RefreshTokenUseCaseImpl refreshTokenUseCase;
    private User activeUser;
    private Clock clock;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(NOW, ZoneOffset.UTC);
        AuthTokenFactory authTokenFactory = new AuthTokenFactory(
                tokenIssuer, refreshTokenRepository, Duration.ofDays(7), clock);
        refreshTokenUseCase = new RefreshTokenUseCaseImpl(refreshTokenRepository, userRepository, authTokenFactory, clock);
        activeUser = new User(UUID.randomUUID(), "user@sentinel.local", "hashed", Role.OPERADOR, true, NOW,
                UUID.randomUUID());
    }

    @Test
    void rotatesTokenAndIssuesNewPair() {
        RefreshToken storedToken = validStoredToken();
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(storedToken));
        when(userRepository.findById(activeUser.id())).thenReturn(Optional.of(activeUser));
        when(tokenIssuer.issueAccessToken(activeUser))
                .thenReturn(new IssuedToken("new-jwt", NOW.plus(Duration.ofMinutes(15))));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthTokens tokens = refreshTokenUseCase.refresh(RAW_TOKEN);

        assertThat(tokens.accessToken()).isEqualTo("new-jwt");
        assertThat(tokens.refreshToken()).isNotEqualTo(RAW_TOKEN);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues().get(0).revoked()).isTrue();
    }

    @Test
    void rejectsUnknownToken() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refreshTokenUseCase.refresh(RAW_TOKEN))
                .isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void rejectsRevokedToken() {
        RefreshToken revoked = validStoredToken().revoke();
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> refreshTokenUseCase.refresh(RAW_TOKEN))
                .isInstanceOf(RefreshTokenRevokedException.class);

        verify(userRepository, never()).findById(any());
    }

    @Test
    void rejectsExpiredToken() {
        RefreshToken expired = new RefreshToken(
                UUID.randomUUID(), activeUser.id(), "hash", NOW.minus(Duration.ofSeconds(1)), false);
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> refreshTokenUseCase.refresh(RAW_TOKEN))
                .isInstanceOf(RefreshTokenExpiredException.class);
    }

    private RefreshToken validStoredToken() {
        return new RefreshToken(UUID.randomUUID(), activeUser.id(), "hash", NOW.plus(Duration.ofDays(1)), false);
    }
}
