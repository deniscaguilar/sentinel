package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public interface UpdateCameraUseCase {

    Camera updateCamera(UUID cameraId, String model, String rtspUrl, String zones);
}
