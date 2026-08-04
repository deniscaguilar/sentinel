package com.sentinel.eventingestion.infrastructure.config;

/** Falha de infraestrutura ao chamar o camera-management-service (RF03) — ver {@link CameraValidationClient}. */
class CameraValidationUnavailableException extends RuntimeException {

    CameraValidationUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
