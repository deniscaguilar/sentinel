package com.sentinel.cameramanagement.application.port.in;

/** Resultado do endpoint de validação (RF04) consumido pelo event-ingestion-service. */
public record CameraValidationResult(boolean valid, boolean active) {

    public static CameraValidationResult notFound() {
        return new CameraValidationResult(false, false);
    }
}
