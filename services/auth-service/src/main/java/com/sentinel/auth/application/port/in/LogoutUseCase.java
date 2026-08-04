package com.sentinel.auth.application.port.in;

public interface LogoutUseCase {

    /**
     * Revoga o refresh token informado. Idempotente: se o token não existir ou
     * já estiver revogado, não faz nada.
     */
    void logout(String rawRefreshToken);
}
