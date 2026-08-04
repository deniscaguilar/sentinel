package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public interface GetCameraUseCase {

    Camera getCamera(UUID cameraId);
}
