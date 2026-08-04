package com.sentinel.auth.infrastructure.web.dto;

import com.sentinel.auth.domain.model.Role;

import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(@NotNull Role role) {
}
