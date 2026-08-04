package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.AuthTokens;
import com.sentinel.auth.application.port.in.RefreshTokenUseCase;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.InvalidCredentialsException;
import com.sentinel.auth.domain.exception.InvalidRefreshTokenException;
import com.sentinel.auth.domain.exception.RefreshTokenExpiredException;
import com.sentinel.auth.domain.exception.RefreshTokenRevokedException;
import com.sentinel.auth.domain.model.RefreshToken;
import com.sentinel.auth.domain.model.User;

import java.time.Clock;

public class RefreshTokenUseCaseImpl implements RefreshTokenUseCase {

    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final UserRepositoryPort userRepository;
    private final AuthTokenFactory authTokenFactory;
    private final Clock clock;

    public RefreshTokenUseCaseImpl(
            RefreshTokenRepositoryPort refreshTokenRepository,
            UserRepositoryPort userRepository,
            AuthTokenFactory authTokenFactory,
            Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.userRepository = userRepository;
        this.authTokenFactory = authTokenFactory;
        this.clock = clock;
    }

    @Override
    public AuthTokens refresh(String rawRefreshToken) {
        String tokenHash = OpaqueRefreshTokenGenerator.hash(rawRefreshToken);
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(InvalidRefreshTokenException::new);

        if (storedToken.revoked()) {
            throw new RefreshTokenRevokedException();
        }
        if (storedToken.isExpired(clock.instant())) {
            throw new RefreshTokenExpiredException();
        }

        User user = userRepository.findById(storedToken.userId())
                .filter(User::canAuthenticate)
                .orElseThrow(InvalidCredentialsException::new);

        refreshTokenRepository.save(storedToken.revoke());

        return authTokenFactory.issueFor(user);
    }
}
