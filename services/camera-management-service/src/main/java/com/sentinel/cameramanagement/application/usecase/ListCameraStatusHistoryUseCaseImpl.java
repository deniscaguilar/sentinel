package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.ListCameraStatusHistoryUseCase;
import com.sentinel.cameramanagement.application.port.in.PagedResult;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.CameraStatusHistoryRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import java.util.UUID;

public class ListCameraStatusHistoryUseCaseImpl implements ListCameraStatusHistoryUseCase {

    private final CameraRepositoryPort cameraRepository;
    private final CameraStatusHistoryRepositoryPort historyRepository;

    public ListCameraStatusHistoryUseCaseImpl(
            CameraRepositoryPort cameraRepository, CameraStatusHistoryRepositoryPort historyRepository) {
        this.cameraRepository = cameraRepository;
        this.historyRepository = historyRepository;
    }

    @Override
    public PagedResult<CameraStatusChange> listHistory(UUID cameraId, int page, int size) {
        if (!cameraRepository.existsById(cameraId)) {
            throw new CameraNotFoundException(cameraId);
        }
        return new PagedResult<>(
                historyRepository.findByCameraId(cameraId, page, size),
                page,
                size,
                historyRepository.countByCameraId(cameraId));
    }
}
