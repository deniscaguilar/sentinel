package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.CameraValidationResult;
import com.sentinel.cameramanagement.application.port.in.ValidateCameraUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;

import java.util.UUID;

public class ValidateCameraUseCaseImpl implements ValidateCameraUseCase {

    private final CameraRepositoryPort cameraRepository;

    public ValidateCameraUseCaseImpl(CameraRepositoryPort cameraRepository) {
        this.cameraRepository = cameraRepository;
    }

    @Override
    public CameraValidationResult validate(UUID cameraId) {
        return cameraRepository.findById(cameraId)
                .map(camera -> new CameraValidationResult(true, camera.isActive()))
                .orElseGet(CameraValidationResult::notFound);
    }
}
