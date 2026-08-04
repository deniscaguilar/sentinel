package com.sentinel.cameramanagement.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;

/** {@code zones} é um array JSON de polígonos serializado como texto (armazenado como jsonb). */
public record UpdateCameraRequest(
        @NotBlank String model,
        @NotBlank String rtspUrl,
        String zones) {
}
