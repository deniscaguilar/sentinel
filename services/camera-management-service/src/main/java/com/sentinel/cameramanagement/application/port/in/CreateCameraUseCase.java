package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public interface CreateCameraUseCase {

    Camera createCamera(UUID siteId, String model, String rtspUrl, String zones);
}
