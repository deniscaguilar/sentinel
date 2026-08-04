package com.sentinel.devicefleet.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;
import java.util.UUID;

public record CreateModelRolloutRequest(@NotBlank String targetModelVersion, @NotEmpty Set<UUID> gatewayIds) {
}
