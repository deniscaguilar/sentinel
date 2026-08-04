package com.sentinel.auth.infrastructure.web.dto;

import com.sentinel.auth.domain.model.Role;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8, message = "senha deve ter ao menos 8 caracteres") String password,
        @NotNull Role role) {
}
