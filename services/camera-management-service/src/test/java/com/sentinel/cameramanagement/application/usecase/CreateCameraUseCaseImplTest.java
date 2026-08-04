package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreateCameraUseCaseImplTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void criaCameraAtivaQuandoSiteExiste() {
        SiteRepositoryPort siteRepository = mockSiteExists(true);
        CameraRepositoryPort cameraRepository = mockCameraRepositorySavingAsIs();
        UUID siteId = UUID.randomUUID();

        Camera camera = new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock)
                .createCamera(siteId, "VIP 3230", "rtsp://camera", null);

        assertThat(camera.siteId()).isEqualTo(siteId);
        assertThat(camera.status()).isEqualTo(CameraStatus.ATIVA);
        assertThat(camera.zones()).isEqualTo("[]");
        assertThat(camera.createdAt()).isEqualTo(clock.instant());
    }

    @Test
    void lancaExcecaoQuandoSiteNaoExiste() {
        SiteRepositoryPort siteRepository = mockSiteExists(false);
        CameraRepositoryPort cameraRepository = mockCameraRepositorySavingAsIs();
        UUID siteId = UUID.randomUUID();

        assertThatThrownBy(() -> new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock)
                .createCamera(siteId, "VIP 3230", "rtsp://camera", null))
                .isInstanceOf(SiteNotFoundException.class);
    }

    private static SiteRepositoryPort mockSiteExists(boolean exists) {
        SiteRepositoryPort repository = mock(SiteRepositoryPort.class);
        when(repository.existsById(any())).thenReturn(exists);
        return repository;
    }

    private static CameraRepositoryPort mockCameraRepositorySavingAsIs() {
        CameraRepositoryPort repository = mock(CameraRepositoryPort.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        return repository;
    }
}
