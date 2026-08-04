package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.UpdateCameraStatusUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.CameraStatusHistoryRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;
import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import java.time.Clock;
import java.util.UUID;

public class UpdateCameraStatusUseCaseImpl implements UpdateCameraStatusUseCase {

    private final CameraRepositoryPort cameraRepository;
    private final CameraStatusHistoryRepositoryPort historyRepository;
    private final Clock clock;

    public UpdateCameraStatusUseCaseImpl(
            CameraRepositoryPort cameraRepository,
            CameraStatusHistoryRepositoryPort historyRepository,
            Clock clock) {
        this.cameraRepository = cameraRepository;
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Override
    public Camera updateStatus(UUID cameraId, CameraStatus newStatus) {
        Camera existing = cameraRepository.findById(cameraId)
                .orElseThrow(() -> new CameraNotFoundException(cameraId));

        CameraStatus previousStatus = existing.status();
        Camera updated = cameraRepository.save(existing.withStatus(newStatus));

        historyRepository.save(new CameraStatusChange(
                UUID.randomUUID(), cameraId, previousStatus, newStatus, clock.instant()));

        return updated;
    }
}
