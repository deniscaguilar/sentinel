package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import java.time.Instant;
import java.util.UUID;

public record CameraResponse(
        UUID id,
        UUID siteId,
        String model,
        String rtspUrl,
        CameraStatus status,
        String zones,
        Instant createdAt,
        UUID tenantId) {

    public static CameraResponse from(Camera camera) {
        return new CameraResponse(
                camera.id(),
                camera.siteId(),
                camera.model(),
                camera.rtspUrl(),
                camera.status(),
                camera.zones(),
                camera.createdAt(),
                camera.tenantId());
    }
}
