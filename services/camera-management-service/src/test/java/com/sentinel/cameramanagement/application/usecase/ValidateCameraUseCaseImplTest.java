package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.in.CameraValidationResult;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** RF04 — critério de aceite: validação usada pelo event-ingestion-service. */
@ExtendWith(MockitoExtension.class)
class ValidateCameraUseCaseImplTest {

    @Mock
    private CameraRepositoryPort cameraRepository;

    @Test
    void retornaValidoEAtivoParaCameraAtiva() {
        UUID cameraId = UUID.randomUUID();
        Camera camera = new Camera(cameraId, UUID.randomUUID(), "VIP 3230", "rtsp://cam", CameraStatus.ATIVA, "[]",
                Instant.now(), UUID.randomUUID());
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.of(camera));

        CameraValidationResult result = new ValidateCameraUseCaseImpl(cameraRepository).validate(cameraId);

        assertThat(result.valid()).isTrue();
        assertThat(result.active()).isTrue();
    }

    @Test
    void retornaValidoENaoAtivoParaCameraInativa() {
        UUID cameraId = UUID.randomUUID();
        Camera camera = new Camera(cameraId, UUID.randomUUID(), "VIP 3230", "rtsp://cam", CameraStatus.INATIVA, "[]",
                Instant.now(), UUID.randomUUID());
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.of(camera));

        CameraValidationResult result = new ValidateCameraUseCaseImpl(cameraRepository).validate(cameraId);

        assertThat(result.valid()).isTrue();
        assertThat(result.active()).isFalse();
    }

    @Test
    void retornaInvalidoParaCameraDesconhecida() {
        UUID cameraId = UUID.randomUUID();
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.empty());

        CameraValidationResult result = new ValidateCameraUseCaseImpl(cameraRepository).validate(cameraId);

        assertThat(result.valid()).isFalse();
        assertThat(result.active()).isFalse();
    }
}
