package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.application.port.in.CameraValidationResult;

public record CameraValidationResponse(boolean valid, boolean active) {

    public static CameraValidationResponse from(CameraValidationResult result) {
        return new CameraValidationResponse(result.valid(), result.active());
    }
}
