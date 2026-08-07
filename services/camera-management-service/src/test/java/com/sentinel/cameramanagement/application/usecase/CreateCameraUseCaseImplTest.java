package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;
import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreateCameraUseCaseImplTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);
    private final UUID tenantId = UUID.randomUUID();

    @Test
    void criaCameraAtivaQuandoSiteExisteNoMesmoTenant() {
        UUID siteId = UUID.randomUUID();
        SiteRepositoryPort siteRepository = mockSite(siteId, tenantId);
        CameraRepositoryPort cameraRepository = mockCameraRepositorySavingAsIs();

        Camera camera = new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock)
                .createCamera(siteId, "VIP 3230", "rtsp://camera", null, tenantId);

        assertThat(camera.siteId()).isEqualTo(siteId);
        assertThat(camera.status()).isEqualTo(CameraStatus.ATIVA);
        assertThat(camera.zones()).isEqualTo("[]");
        assertThat(camera.createdAt()).isEqualTo(clock.instant());
        assertThat(camera.tenantId()).isEqualTo(tenantId);
    }

    @Test
    void lancaExcecaoQuandoSiteNaoExiste() {
        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(any())).thenReturn(Optional.empty());
        CameraRepositoryPort cameraRepository = mockCameraRepositorySavingAsIs();
        UUID siteId = UUID.randomUUID();

        assertThatThrownBy(() -> new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock)
                .createCamera(siteId, "VIP 3230", "rtsp://camera", null, tenantId))
                .isInstanceOf(SiteNotFoundException.class);
    }

    @Test
    void lancaExcecaoQuandoSitePertenceAOutroTenant() {
        UUID siteId = UUID.randomUUID();
        SiteRepositoryPort siteRepository = mockSite(siteId, UUID.randomUUID());
        CameraRepositoryPort cameraRepository = mockCameraRepositorySavingAsIs();

        assertThatThrownBy(() -> new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock)
                .createCamera(siteId, "VIP 3230", "rtsp://camera", null, tenantId))
                .isInstanceOf(SiteNotFoundException.class);
    }

    private static SiteRepositoryPort mockSite(UUID siteId, UUID siteTenantId) {
        SiteRepositoryPort repository = mock(SiteRepositoryPort.class);
        Site site = new Site(siteId, "Site", "Endereço", SiteStatus.ATIVO, Instant.now(), siteTenantId);
        when(repository.findById(siteId)).thenReturn(Optional.of(site));
        return repository;
    }

    private static CameraRepositoryPort mockCameraRepositorySavingAsIs() {
        CameraRepositoryPort repository = mock(CameraRepositoryPort.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        return repository;
    }
}
