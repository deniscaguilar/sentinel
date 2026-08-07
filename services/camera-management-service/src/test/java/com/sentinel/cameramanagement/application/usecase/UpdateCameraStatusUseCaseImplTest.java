package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.CameraStatusHistoryRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;
import com.sentinel.cameramanagement.domain.model.CameraStatusChange;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RF05 — toda mudança de status de câmera deve ficar registrada em histórico. */
@ExtendWith(MockitoExtension.class)
class UpdateCameraStatusUseCaseImplTest {

    @Mock
    private CameraRepositoryPort cameraRepository;

    @Mock
    private CameraStatusHistoryRepositoryPort historyRepository;

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void registraHistoricoAoMudarStatus() {
        UUID cameraId = UUID.randomUUID();
        Camera existing = new Camera(
                cameraId, UUID.randomUUID(), "VIP 3230", "rtsp://cam", CameraStatus.ATIVA, "[]", Instant.now(),
                UUID.randomUUID());
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.of(existing));
        when(cameraRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Camera updated = new UpdateCameraStatusUseCaseImpl(cameraRepository, historyRepository, clock)
                .updateStatus(cameraId, CameraStatus.MANUTENCAO);

        assertThat(updated.status()).isEqualTo(CameraStatus.MANUTENCAO);

        ArgumentCaptor<CameraStatusChange> captor = ArgumentCaptor.forClass(CameraStatusChange.class);
        verify(historyRepository).save(captor.capture());
        CameraStatusChange change = captor.getValue();
        assertThat(change.cameraId()).isEqualTo(cameraId);
        assertThat(change.previousStatus()).isEqualTo(CameraStatus.ATIVA);
        assertThat(change.newStatus()).isEqualTo(CameraStatus.MANUTENCAO);
        assertThat(change.changedAt()).isEqualTo(clock.instant());
    }

    @Test
    void lancaExcecaoQuandoCameraNaoExiste() {
        UUID cameraId = UUID.randomUUID();
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> new UpdateCameraStatusUseCaseImpl(cameraRepository, historyRepository, clock)
                .updateStatus(cameraId, CameraStatus.INATIVA))
                .isInstanceOf(CameraNotFoundException.class);
    }
}
