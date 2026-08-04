package com.sentinel.cameramanagement.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Registro de auditoria simples de mudança de status de uma câmera (RF05). */
public record CameraStatusChange(
        UUID id,
        UUID cameraId,
        CameraStatus previousStatus,
        CameraStatus newStatus,
        Instant changedAt) {
}
