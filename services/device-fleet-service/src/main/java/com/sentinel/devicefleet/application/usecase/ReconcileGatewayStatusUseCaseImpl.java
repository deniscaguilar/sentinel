package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.ReconcileGatewayStatusUseCase;
import com.sentinel.devicefleet.application.port.out.FleetAlertPublisherPort;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.GatewayStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * RF03/RF05: recalcula o status de cada gateway a partir do último heartbeat e
 * dispara o alerta de offline (RF05) exatamente na transição para OFFLINE — não a
 * cada ciclo, enquanto o mesmo episódio de indisponibilidade persistir
 * ({@link Gateway#offlineAlertedAt()}, limpo automaticamente no próximo heartbeat).
 * RNF01: uma única consulta indexada por ciclo (ver GatewayRepositoryPort#findAll) —
 * seguro até 20.000 gateways.
 */
public class ReconcileGatewayStatusUseCaseImpl implements ReconcileGatewayStatusUseCase {

    private final GatewayRepositoryPort gatewayRepository;
    private final FleetAlertPublisherPort alertPublisher;
    private final Duration delayedAfter;
    private final Duration offlineAfter;
    private final Clock clock;

    public ReconcileGatewayStatusUseCaseImpl(
            GatewayRepositoryPort gatewayRepository,
            FleetAlertPublisherPort alertPublisher,
            Duration delayedAfter,
            Duration offlineAfter,
            Clock clock) {
        this.gatewayRepository = gatewayRepository;
        this.alertPublisher = alertPublisher;
        this.delayedAfter = delayedAfter;
        this.offlineAfter = offlineAfter;
        this.clock = clock;
    }

    @Override
    public void reconcile() {
        Instant now = clock.instant();
        for (Gateway gateway : gatewayRepository.findAll()) {
            GatewayStatus newStatus = gateway.computeStatus(now, delayedAfter, offlineAfter);
            boolean statusChanged = newStatus != gateway.status();
            // Um gateway nunca conectado já nasce OFFLINE (Gateway.provisioned) — sem esta checagem
            // independente de statusChanged, ele jamais dispararia o alerta RF05 (nunca haveria
            // transição detectável, mesmo ultrapassando o limiar de offlineAfter).
            boolean needsOfflineAlert = newStatus == GatewayStatus.OFFLINE && gateway.offlineAlertedAt() == null;
            if (!statusChanged && !needsOfflineAlert) {
                continue;
            }

            Gateway updated = statusChanged ? gateway.withStatus(newStatus) : gateway;
            if (needsOfflineAlert) {
                alertPublisher.publishGatewayOffline(updated, now);
                updated = updated.withOfflineAlertedAt(now);
            }
            gatewayRepository.save(updated);
        }
    }
}
