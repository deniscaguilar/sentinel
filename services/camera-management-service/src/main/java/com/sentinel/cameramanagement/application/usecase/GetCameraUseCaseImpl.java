package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.GetCameraUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;

import java.util.UUID;

public class GetCameraUseCaseImpl implements GetCameraUseCase {

    private final CameraRepositoryPort cameraRepository;

    public GetCameraUseCaseImpl(CameraRepositoryPort cameraRepository) {
        this.cameraRepository = cameraRepository;
    }

    @Override
    public Camera getCamera(UUID cameraId) {
        return cameraRepository.findById(cameraId).orElseThrow(() -> new CameraNotFoundException(cameraId));
    }
}
