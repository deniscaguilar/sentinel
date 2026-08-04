package com.sentinel.cameramanagement.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Set;
import java.util.UUID;

public record CreateGatewayRequest(
        @NotNull UUID siteId,
        @NotBlank String modelVersion,
        Set<UUID> cameraIds) {
}
