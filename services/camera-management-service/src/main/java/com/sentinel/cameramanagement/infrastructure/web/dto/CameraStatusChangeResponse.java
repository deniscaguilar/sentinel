package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.CameraStatus;
import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import java.time.Instant;
import java.util.UUID;

public record CameraStatusChangeResponse(
        UUID id,
        UUID cameraId,
        CameraStatus previousStatus,
        CameraStatus newStatus,
        Instant changedAt) {

    public static CameraStatusChangeResponse from(CameraStatusChange change) {
        return new CameraStatusChangeResponse(
                change.id(), change.cameraId(), change.previousStatus(), change.newStatus(), change.changedAt());
    }
}
