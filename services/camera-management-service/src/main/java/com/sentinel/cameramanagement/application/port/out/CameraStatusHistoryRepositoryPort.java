package com.sentinel.cameramanagement.application.port.out;

import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import java.util.List;
import java.util.UUID;

public interface CameraStatusHistoryRepositoryPort {

    CameraStatusChange save(CameraStatusChange change);

    List<CameraStatusChange> findByCameraId(UUID cameraId, int page, int size);

    long countByCameraId(UUID cameraId);
}
