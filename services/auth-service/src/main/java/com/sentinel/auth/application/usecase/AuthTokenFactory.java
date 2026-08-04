package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.AuthTokens;
import com.sentinel.auth.application.port.out.IssuedToken;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.TokenIssuerPort;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.domain.model.User;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Emite um novo par access/refresh token e persiste o refresh token com hash.
 * Compartilhado entre login e refresh para não duplicar a lógica de emissão.
 */
public final class AuthTokenFactory {

    private final TokenIssuerPort tokenIssuer;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final Duration refreshTokenTtl;
    private final Clock clock;

    public AuthTokenFactory(
            TokenIssuerPort tokenIssuer,
            RefreshTokenRepositoryPort refreshTokenRepository,
            Duration refreshTokenTtl,
            Clock clock) {
        this.tokenIssuer = tokenIssuer;
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenTtl = refreshTokenTtl;
        this.clock = clock;
    }

    AuthTokens issueFor(User user) {
        IssuedToken accessToken = tokenIssuer.issueAccessToken(user);

        String rawRefreshToken = OpaqueRefreshTokenGenerator.generate();
        Instant now = clock.instant();
        RefreshToken refreshToken = new RefreshToken(
                UUID.randomUUID(),
                user.id(),
                OpaqueRefreshTokenGenerator.hash(rawRefreshToken),
                now.plus(refreshTokenTtl),
                false);
        refreshTokenRepository.save(refreshToken);

        long expiresIn = Duration.between(now, accessToken.expiresAt()).getSeconds();
        return new AuthTokens(accessToken.token(), rawRefreshToken, expiresIn);
    }
}
