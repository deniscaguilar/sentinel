package com.sentinel.auth.infrastructure.config;

import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/** Principal autenticado via JWT — carrega o tenant do usuário para escopo de dados (RF04). */
public record AuthenticatedUser(UUID userId, UUID tenantId) implements AuthenticatedPrincipal {

    @Override
    public String getName() {
        return userId.toString();
    }

    public static AuthenticatedUser current() {
        return (AuthenticatedUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
