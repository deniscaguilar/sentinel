package com.sentinel.cameramanagement.application.port.out;

import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CameraRepositoryPort {

    Camera save(Camera camera);

    Optional<Camera> findById(UUID id);

    List<Camera> findBySiteId(UUID siteId, int page, int size);

    long countBySiteId(UUID siteId);

    boolean existsById(UUID id);
}
