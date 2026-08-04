package com.sentinel.cameramanagement.application.usecase;

import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.domain.exception.CameraNotFoundException;
import com.sentinel.cameramanagement.domain.exception.SiteNotFoundException;
import com.sentinel.cameramanagement.domain.model.Gateway;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CreateGatewayUseCaseImplTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-08-03T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void criaGatewayQuandoSiteECamerasExistem() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();

        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.existsById(siteId)).thenReturn(true);

        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        when(cameraRepository.existsById(cameraId)).thenReturn(true);

        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);
        when(gatewayRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        Gateway gateway = new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(cameraId));

        assertThat(gateway.siteId()).isEqualTo(siteId);
        assertThat(gateway.modelVersion()).isEqualTo("yolox-1.2.0");
        assertThat(gateway.cameraIds()).containsExactly(cameraId);
    }

    @Test
    void lancaExcecaoQuandoSiteNaoExiste() {
        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.existsById(any())).thenReturn(false);
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(UUID.randomUUID(), "yolox-1.2.0", Set.of()))
                .isInstanceOf(SiteNotFoundException.class);
    }

    @Test
    void lancaExcecaoQuandoCameraNaoExiste() {
        UUID siteId = UUID.randomUUID();
        UUID cameraId = UUID.randomUUID();

        SiteRepositoryPort siteRepository = mock(SiteRepositoryPort.class);
        when(siteRepository.existsById(siteId)).thenReturn(true);
        CameraRepositoryPort cameraRepository = mock(CameraRepositoryPort.class);
        when(cameraRepository.existsById(eq(cameraId))).thenReturn(false);
        GatewayRepositoryPort gatewayRepository = mock(GatewayRepositoryPort.class);

        assertThatThrownBy(() -> new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock)
                .createGateway(siteId, "yolox-1.2.0", Set.of(cameraId)))
                .isInstanceOf(CameraNotFoundException.class);
    }
}
