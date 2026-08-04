package com.sentinel.eventingestion.application.port.out;

/** Resultado de {@link CameraValidationPort#validate} — espelha a resposta de RF04 do camera-management-service. */
public record CameraValidationOutcome(boolean valid, boolean active) {
}
