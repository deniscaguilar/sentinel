package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.CreateGatewayUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Gateway;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

public class CreateGatewayUseCaseImpl implements CreateGatewayUseCase {

    private final SiteRepositoryPort siteRepository;
    private final CameraRepositoryPort cameraRepository;
    private final GatewayRepositoryPort gatewayRepository;
    private final Clock clock;

    public CreateGatewayUseCaseImpl(
            SiteRepositoryPort siteRepository,
            CameraRepositoryPort cameraRepository,
            GatewayRepositoryPort gatewayRepository,
            Clock clock) {
        this.siteRepository = siteRepository;
        this.cameraRepository = cameraRepository;
        this.gatewayRepository = gatewayRepository;
        this.clock = clock;
    }

    @Override
    public Gateway createGateway(UUID siteId, String modelVersion, Set<UUID> cameraIds, UUID tenantId) {
        siteRepository.findById(siteId)
                .filter(site -> site.tenantId().equals(tenantId))
                .orElseThrow(() -> new SiteNotFoundException(siteId));
        validateCamerasBelongToTenant(cameraIds, tenantId);

        Gateway gateway = new Gateway(
                UUID.randomUUID(), siteId, modelVersion, clock.instant(), Set.copyOf(cameraIds), tenantId);
        return gatewayRepository.save(gateway);
    }

    private void validateCamerasBelongToTenant(Set<UUID> cameraIds, UUID tenantId) {
        for (UUID cameraId : cameraIds) {
            cameraRepository.findById(cameraId)
                    .filter(camera -> camera.tenantId().equals(tenantId))
                    .orElseThrow(() -> new CameraNotFoundException(cameraId));
        }
    }
}
