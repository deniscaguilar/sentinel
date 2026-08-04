package com.sentinel.cameramanagement.application.port.in;

import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import java.util.UUID;

/** RF05: cada mudança de status é registrada em histórico de auditoria. */
public interface UpdateCameraStatusUseCase {

    Camera updateStatus(UUID cameraId, CameraStatus newStatus);
}
