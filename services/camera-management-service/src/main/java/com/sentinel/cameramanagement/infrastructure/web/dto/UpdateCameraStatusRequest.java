package com.sentinel.cameramanagement.infrastructure.web.dto;

import com.sentinel.cameramanagement.domain.model.CameraStatus;

import jakarta.validation.constraints.NotNull;

public record UpdateCameraStatusRequest(@NotNull CameraStatus status) {
}
