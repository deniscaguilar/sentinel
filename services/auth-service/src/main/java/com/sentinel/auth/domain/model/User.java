package com.sentinel.auth.domain.model;

import java.time.Instant;
import java.util.UUID;

public record User(
        UUID id,
        String email,
        String passwordHash,
        Role role,
        boolean active,
        Instant createdAt,
        UUID tenantId) {

    public User {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("email não pode ser vazio");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("passwordHash não pode ser vazio");
        }
        if (role == null) {
            throw new IllegalArgumentException("role não pode ser nulo");
        }
        if (tenantId == null) {
            throw new IllegalArgumentException("tenantId não pode ser nulo");
        }
    }

    public User withRole(Role newRole) {
        return new User(id, email, passwordHash, newRole, active, createdAt, tenantId);
    }

    public boolean canAuthenticate() {
        return active;
    }
}
