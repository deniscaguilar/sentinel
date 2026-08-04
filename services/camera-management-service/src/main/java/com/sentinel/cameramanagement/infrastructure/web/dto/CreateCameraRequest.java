package com.sentinel.cameramanagement.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/** {@code zones} é um array JSON de polígonos serializado como texto (armazenado como jsonb). */
public record CreateCameraRequest(
        @NotNull UUID siteId,
        @NotBlank String model,
        @NotBlank String rtspUrl,
        String zones) {
}
