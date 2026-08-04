package com.sentinel.cameramanagement.domain.exception;

import java.util.UUID;

public class CameraNotFoundException extends RuntimeException {

    public CameraNotFoundException(UUID cameraId) {
        super("Câmera não encontrada: " + cameraId);
    }
}
