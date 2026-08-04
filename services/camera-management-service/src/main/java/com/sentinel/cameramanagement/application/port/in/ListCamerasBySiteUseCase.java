package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public interface ListCamerasBySiteUseCase {

    PagedResult<Camera> listCamerasBySite(UUID siteId, int page, int size);
}
