package com.sentinel.cameramanagement.application.port.in;

import java.util.UUID;

/**
 * RF04: endpoint consumido por outros serviços (event-ingestion-service) em
 * caminho de processamento de evento — RNF01 exige resposta em &lt; 100ms.
 */
public interface ValidateCameraUseCase {

    CameraValidationResult validate(UUID cameraId);
}
