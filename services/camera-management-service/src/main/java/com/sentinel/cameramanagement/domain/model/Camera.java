package com.sentinel.cameramanagement.domain.model;

import java.time.Instant;
import java.util.UUID;

public record Camera(
        UUID id,
        UUID siteId,
        String model,
        String rtspUrl,
        CameraStatus status,
        String zones,
        Instant createdAt,
        UUID tenantId) {

    public Camera withStatus(CameraStatus newStatus) {
        return new Camera(id, siteId, model, rtspUrl, newStatus, zones, createdAt, tenantId);
    }

    public boolean isActive() {
        return status == CameraStatus.ATIVA;
    }
}
