package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import java.util.UUID;

/** RF05: histórico de mudança de status de câmera. */
public interface ListCameraStatusHistoryUseCase {

    PagedResult<CameraStatusChange> listHistory(UUID cameraId, int page, int size);
}
