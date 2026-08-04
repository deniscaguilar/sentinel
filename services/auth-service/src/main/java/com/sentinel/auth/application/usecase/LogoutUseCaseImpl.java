package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.LogoutUseCase;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.domain.model.RefreshToken;

public class LogoutUseCaseImpl implements LogoutUseCase {

    private final RefreshTokenRepositoryPort refreshTokenRepository;

    public LogoutUseCaseImpl(RefreshTokenRepositoryPort refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Override
    public void logout(String rawRefreshToken) {
        String tokenHash = OpaqueRefreshTokenGenerator.hash(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(tokenHash)
                .filter(token -> !token.revoked())
                .map(RefreshToken::revoke)
                .ifPresent(refreshTokenRepository::save);
    }
}
