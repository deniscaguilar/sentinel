package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.FleetStatus;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetFleetStatusUseCaseImplTest {

    @Mock
    private GatewayRepositoryPort gatewayRepository;

    @Test
    void agregaContagensPorStatusParaOSiteInformado() {
        UUID siteId = UUID.randomUUID();
        Map<GatewayStatus, Long> counts = new EnumMap<>(GatewayStatus.class);
        counts.put(GatewayStatus.ONLINE, 3L);
        counts.put(GatewayStatus.OFFLINE, 1L);
        when(gatewayRepository.countByStatus(siteId)).thenReturn(counts);

        FleetStatus status = new GetFleetStatusUseCaseImpl(gatewayRepository).getFleetStatus(siteId);

        assertThat(status.online()).isEqualTo(3);
        assertThat(status.delayed()).isZero();
        assertThat(status.offline()).isEqualTo(1);
    }

    @Test
    void siteIdNuloAgregaTodosOsSites() {
        when(gatewayRepository.countByStatus(null)).thenReturn(Map.of(GatewayStatus.ONLINE, 5L));

        FleetStatus status = new GetFleetStatusUseCaseImpl(gatewayRepository).getFleetStatus(null);

        assertThat(status.online()).isEqualTo(5);
    }
}
