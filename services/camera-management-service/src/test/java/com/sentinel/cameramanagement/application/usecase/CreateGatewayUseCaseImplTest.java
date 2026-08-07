package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Camera;
import com.sentinel.cameramanagement.domain.model.CameraStatus;
import com.sentinel.cameramanagement.domain.model.Gateway;
import com.sentinel.cameramanagement.domain.model.Site;
import com.sentinel.cameramanagement.domain.model.SiteStatus;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreateGatewayUseCaseImplTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);
    private final UUID tenantId = UUID.randomUUID();

    @Test
    void criaGatewayQuandoSiteECamerasExistemNoMesmoTenant() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();

        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(siteId)).thenReturn(Optional.of(site(siteId, tenantId)));

        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.of(camera(cameraId, tenantId)));

        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);
        when(gatewayRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Gateway gateway = new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(cameraId), tenantId);

        assertThat(gateway.siteId()).isEqualTo(siteId);
        assertThat(gateway.modelVersion()).isEqualTo("yolox-1.2.0");
        assertThat(gateway.cameraIds()).containsExactly(cameraId);
        assertThat(gateway.tenantId()).isEqualTo(tenantId);
    }

    @Test
    void lancaExcecaoQuandoSiteNaoExiste() {
        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(any())).thenReturn(Optional.empty());
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(UUID.randomUUID(), "yolox-1.2.0", Set.of(), tenantId))
                .isInstanceOf(SiteNotFoundException.class);
    }

    @Test
    void lancaExcecaoQuandoSitePertenceAOutroTenant() {
        UUID siteId = UUID.randomUUID();
        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(siteId)).thenReturn(Optional.of(site(siteId, UUID.randomUUID())));
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(), tenantId))
                .isInstanceOf(SiteNotFoundException.class);
    }

    @Test
    void lancaExcecaoQuandoCameraNaoExiste() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();

        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(siteId)).thenReturn(Optional.of(site(siteId, tenantId)));
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.empty());
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(cameraId), tenantId))
                .isInstanceOf(CameraNotFoundException.class);
    }

    @Test
    void lancaExcecaoQuandoCameraPertenceAOutroTenant() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();

        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.findById(siteId)).thenReturn(Optional.of(site(siteId, tenantId)));
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        when(cameraRepository.findById(cameraId)).thenReturn(Optional.of(camera(cameraId, UUID.randomUUID())));
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(cameraId), tenantId))
                .isInstanceOf(CameraNotFoundException.class);
    }

    private static Site site(UUID id, UUID tenantId) {
        return new Site(id, "Site", "Endereço", SiteStatus.ATIVO, Instant.now(), tenantId);
    }

    private static Camera camera(UUID id, UUID tenantId) {
        return new Camera(id, UUID.randomUUID(), "VIP 3230", "rtsp://camera", CameraStatus.ATIVA, "[]",
                Instant.now(), tenantId);
    }
}
