package com.sentinel.auth.application.port.in;

import com.sentinel.auth.domain.exception.InvalidCredentialsException;

public interface LoginUseCase {

    /**
     * @throws InvalidCredentialsException se e-mail/senha não conferirem ou o usuário estiver inativo
     */
    AuthTokens login(String email, String rawPassword);
}
