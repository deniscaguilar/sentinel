package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.exception.InvalidRefreshTokenException;
import com.sentinel.auth.domain.exception.RefreshTokenExpiredException;
import com.sentinel.auth.domain.exception.RefreshTokenRevokedException;

public interface RefreshTokenUseCase {

    /**
     * Rotaciona o refresh token: o token informado é revogado e um novo par de
     * tokens é emitido.
     *
     * @throws InvalidRefreshTokenException se o token não existir
     * @throws RefreshTokenExpiredException se o token estiver expirado
     * @throws RefreshTokenRevokedException se o token já tiver sido revogado
     */
    AuthTokens refresh(String rawRefreshToken);
}
