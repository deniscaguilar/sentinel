package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public interface CreateCameraUseCase {

    /**
     * @throws com.sentinel.cameramanagement.domain.exception.SiteNotFoundException se o site não existir
     *                                                                                ou pertencer a outro tenant
     */
    Camera createCamera(UUID siteId, String model, String rtspUrl, String zones, UUID tenantId);
}
