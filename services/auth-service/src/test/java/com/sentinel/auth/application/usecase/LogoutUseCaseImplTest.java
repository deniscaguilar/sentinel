package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.domain.model.RefreshToken;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LogoutUseCaseImplTest {

    @Mock
    private RefreshTokenRepositoryPort refreshTokenRepository;

    private LogoutUseCaseImpl logoutUseCase;

    @BeforeEach
    void setUp() {
        logoutUseCase = new LogoutUseCaseImpl(refreshTokenRepository);
    }

    @Test
    void revokesExistingActiveToken() {
        RefreshToken active = new RefreshToken(
                UUID.randomUUID(), UUID.randomUUID(), "hash", Instant.now().plusSeconds(3600), false);
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(active));

        logoutUseCase.logout("raw-token");

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(captor.capture());
        assertThat(captor.getValue().revoked()).isTrue();
    }

    @Test
    void isIdempotentWhenTokenAlreadyRevoked() {
        RefreshToken revoked = new RefreshToken(
                UUID.randomUUID(), UUID.randomUUID(), "hash", Instant.now().plusSeconds(3600), true);
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.of(revoked));

        logoutUseCase.logout("raw-token");

        verify(refreshTokenRepository, never()).save(any());
    }

    @Test
    void doesNothingWhenTokenDoesNotExist() {
        when(refreshTokenRepository.findByTokenHash(any())).thenReturn(Optional.empty());

        logoutUseCase.logout("unknown-token");

        verify(refreshTokenRepository, never()).save(any());
    }
}
