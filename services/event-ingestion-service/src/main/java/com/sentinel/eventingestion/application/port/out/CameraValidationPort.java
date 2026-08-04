package com.sentinel.eventingestion.application.port.out;

import java.util.UUID;

/**
 * RF03: valida {@code camera_id} consultando o camera-management-service
 * (RF04 daquele serviço), com cache local curto (~60s) para não sobrecarregar.
 * Implementações devem lançar uma exceção de runtime quando o serviço estiver
 * inacessível (falha de infraestrutura, não deve ser tratado como câmera
 * inválida) — a chamada só retorna normalmente quando há uma resposta
 * definitiva (câmera existe/não existe, ativa/inativa).
 */
public interface CameraValidationPort {

    CameraValidationOutcome validate(UUID cameraId);
}
