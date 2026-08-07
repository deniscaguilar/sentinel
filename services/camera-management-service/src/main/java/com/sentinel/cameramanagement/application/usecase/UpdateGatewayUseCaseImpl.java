package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.UpdateGatewayUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.exception.GatewayNotFoundException;
import com.sentinel.cameramanagement.domain.model.Gateway;

import java.time.Clock;
import java.util.Set;
import java.util.UUID;

public class UpdateGatewayUseCaseImpl implements UpdateGatewayUseCase {

    private final GatewayRepositoryPort gatewayRepository;
    private final CameraRepositoryPort cameraRepository;
    private final Clock clock;

    public UpdateGatewayUseCaseImpl(
            GatewayRepositoryPort gatewayRepository, CameraRepositoryPort cameraRepository, Clock clock) {
        this.gatewayRepository = gatewayRepository;
        this.cameraRepository = cameraRepository;
        this.clock = clock;
    }

    @Override
    public Gateway updateGateway(UUID gatewayId, String modelVersion, Set<UUID> cameraIds) {
        Gateway existing = gatewayRepository.findById(gatewayId)
                .orElseThrow(() -> new GatewayNotFoundException(gatewayId));
        validateCamerasExist(cameraIds);

        Gateway updated = new Gateway(
                existing.id(), existing.siteId(), modelVersion, clock.instant(), Set.copyOf(cameraIds),
                existing.tenantId());

        return gatewayRepository.save(updated);
    }

    private void validateCamerasExist(Set<UUID> cameraIds) {
        for (UUID cameraId : cameraIds) {
            if (!cameraRepository.existsById(cameraId)) {
                throw new CameraNotFoundException(cameraId);
            }
        }
    }
}
