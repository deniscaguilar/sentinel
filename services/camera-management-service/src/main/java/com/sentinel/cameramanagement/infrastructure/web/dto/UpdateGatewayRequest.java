package com.sentinel.cameramanagement.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.Set;
import java.util.UUID;

public record UpdateGatewayRequest(
        @NotBlank String modelVersion,
        Set<UUID> cameraIds) {
}
