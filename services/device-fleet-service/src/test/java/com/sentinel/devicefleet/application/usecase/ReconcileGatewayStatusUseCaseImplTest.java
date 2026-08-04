package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.out.FleetAlertPublisherPort;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** RF03/RF05: cobre a transição de status e o disparo (uma única vez por episódio) do alerta de offline. */
class ReconcileGatewayStatusUseCaseImplTest {

    private static final Duration DELAYED_AFTER = Duration.ofMinutes(5);
    private static final Duration OFFLINE_AFTER = Duration.ofMinutes(15);
    private static final Instant NOW = Instant.parse("2026-08-03T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private GatewayRepositoryPort gatewayRepository;
    private FleetAlertPublisherPort alertPublisher;
    private ReconcileGatewayStatusUseCaseImpl useCase;

    @BeforeEach
    void setUp() {
        gatewayRepository = mock(GatewayRepositoryPort.class);
        alertPublisher = mock(FleetAlertPublisherPort.class);
        when(gatewayRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        useCase = new ReconcileGatewayStatusUseCaseImpl(gatewayRepository, alertPublisher, DELAYED_AFTER, OFFLINE_AFTER, FIXED_CLOCK);
    }

    @Test
    void gatewayQueUltrapassaOLimiarDeOfflineDisparaAlertaUmaVez() {
        Gateway gateway = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", NOW.minus(Duration.ofMinutes(30)));
        when(gatewayRepository.findAll()).thenReturn(List.of(gateway));

        useCase.reconcile();

        var captor = org.mockito.ArgumentCaptor.forClass(Gateway.class);
        verify(gatewayRepository).save(captor.capture());
        assertThat(captor.getValue().status()).isEqualTo(GatewayStatus.OFFLINE);
        assertThat(captor.getValue().offlineAlertedAt()).isEqualTo(NOW);
        verify(alertPublisher, times(1)).publishGatewayOffline(any(), org.mockito.ArgumentMatchers.eq(NOW));
    }

    @Test
    void gatewayJaOfflineComAlertaJaDisparadoNaoReenviaAlerta() {
        Gateway alreadyOffline = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", NOW.minus(Duration.ofMinutes(30)))
                .withStatus(GatewayStatus.OFFLINE)
                .withOfflineAlertedAt(NOW.minus(Duration.ofMinutes(5)));
        when(gatewayRepository.findAll()).thenReturn(List.of(alreadyOffline));

        useCase.reconcile();

        verify(alertPublisher, never()).publishGatewayOffline(any(), any());
        verify(gatewayRepository, never()).save(any());
    }

    @Test
    void gatewayOnlineNaoMudaDeStatusENaoSalva() {
        Gateway online = Gateway.provisioned(UUID.randomUUID(), UUID.randomUUID(), "thing", "arn", NOW.minus(Duration.ofMinutes(30)))
                .withHeartbeat(NOW.minusSeconds(10));
        when(gatewayRepository.findAll()).thenReturn(List.of(online));

        useCase.reconcile();

        verify(gatewayRepository, never()).save(any());
        verify(alertPublisher, never()).publishGatewayOffline(any(), any());
    }
}
