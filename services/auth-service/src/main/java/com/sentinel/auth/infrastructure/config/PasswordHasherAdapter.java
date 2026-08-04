package com.sentinel.auth.infrastructure.config;

import com.sentinel.auth.application.port.out.PasswordHasherPort;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Adapta o {@link PasswordEncoder} (bcrypt) do Spring Security ao port/out da
 * camada de aplicação (RNF01) — o usecase nunca importa uma classe do Spring.
 */
@Component
class PasswordHasherAdapter implements PasswordHasherPort {

    private final PasswordEncoder encoder;

    PasswordHasherAdapter(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }
}
