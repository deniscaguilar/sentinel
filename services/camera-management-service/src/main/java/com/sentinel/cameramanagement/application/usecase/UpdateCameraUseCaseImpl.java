package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.UpdateCameraUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public class UpdateCameraUseCaseImpl implements UpdateCameraUseCase {

    private final CameraRepositoryPort cameraRepository;

    public UpdateCameraUseCaseImpl(CameraRepositoryPort cameraRepository) {
        this.cameraRepository = cameraRepository;
    }

    @Override
    public Camera updateCamera(UUID cameraId, String model, String rtspUrl, String zones) {
        Camera existing = cameraRepository.findById(cameraId)
                .orElseThrow(() -> new CameraNotFoundException(cameraId));

        Camera updated = new Camera(
                existing.id(),
                existing.siteId(),
                model,
                rtspUrl,
                existing.status(),
                zones == null ? existing.zones() : zones,
                existing.createdAt(),
                existing.tenantId());

        return cameraRepository.save(updated);
    }
}
