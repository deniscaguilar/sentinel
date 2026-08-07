package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.CreateCameraUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import java.time.Clock;
import java.util.UUID;

public class CreateCameraUseCaseImpl implements CreateCameraUseCase {

    private final SiteRepositoryPort siteRepository;
    private final CameraRepositoryPort cameraRepository;
    private final Clock clock;

    public CreateCameraUseCaseImpl(
            SiteRepositoryPort siteRepository, CameraRepositoryPort cameraRepository, Clock clock) {
        this.siteRepository = siteRepository;
        this.cameraRepository = cameraRepository;
        this.clock = clock;
    }

    @Override
    public Camera createCamera(UUID siteId, String model, String rtspUrl, String zones, UUID tenantId) {
        siteRepository.findById(siteId)
                .filter(site -> site.tenantId().equals(tenantId))
                .orElseThrow(() -> new SiteNotFoundException(siteId));

        Camera camera = new Camera(
                UUID.randomUUID(),
                siteId,
                model,
                rtspUrl,
                CameraStatus.ATIVA,
                zones == null ? "[]" : zones,
                clock.instant(),
                tenantId);

        return cameraRepository.save(camera);
    }
}
