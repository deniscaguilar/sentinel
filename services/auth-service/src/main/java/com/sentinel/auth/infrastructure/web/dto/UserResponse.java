package com.sentinel.auth.infrastructure.web.dto;

import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import java.time.Instant;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        Role role,
        boolean active,
        Instant createdAt,
        UUID tenantId) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.id(), user.email(), user.role(), user.active(), user.createdAt(), user.tenantId());
    }
}
