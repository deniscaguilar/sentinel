package com.sentinel.devicefleet.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * RF01-RF05: gateway registrado na frota. {@code iotThingName}/{@code iotCertificateArn}
 * vêm do registro em AWS IoT Device Management (RF01); {@code status}/{@code
 * lastHeartbeatAt} refletem a telemetria recebida (RF02/RF03); {@code offlineAlertedAt}
 * evita reenviar o alerta de offline (RF05) a cada ciclo de reconciliação enquanto o
 * mesmo episódio de indisponibilidade persiste.
 */
public record Gateway(
        UUID id,
        UUID siteId,
        String iotThingName,
        String iotCertificateArn,
        String modelVersion,
        GatewayStatus status,
        Instant lastHeartbeatAt,
        Instant offlineAlertedAt,
        Instant provisionedAt) {

    public static Gateway provisioned(UUID id, UUID siteId, String iotThingName, String iotCertificateArn, Instant provisionedAt) {
        return new Gateway(id, siteId, iotThingName, iotCertificateArn, null, GatewayStatus.OFFLINE, null, null, provisionedAt);
    }

    /** RF02: um heartbeat recebido sempre traz o gateway de volta a ONLINE e limpa o episódio de offline (RF05). */
    public Gateway withHeartbeat(Instant receivedAt) {
        return new Gateway(id, siteId, iotThingName, iotCertificateArn, modelVersion, GatewayStatus.ONLINE, receivedAt, null, provisionedAt);
    }

    /** RF04: aplicado após confirmação de rollout (ack de aplicação). */
    public Gateway withModelVersion(String newModelVersion) {
        return new Gateway(id, siteId, iotThingName, iotCertificateArn, newModelVersion, status, lastHeartbeatAt, offlineAlertedAt, provisionedAt);
    }

    public Gateway withStatus(GatewayStatus newStatus) {
        return new Gateway(id, siteId, iotThingName, iotCertificateArn, modelVersion, newStatus, lastHeartbeatAt, offlineAlertedAt, provisionedAt);
    }

    public Gateway withOfflineAlertedAt(Instant alertedAt) {
        return new Gateway(id, siteId, iotThingName, iotCertificateArn, modelVersion, status, lastHeartbeatAt, alertedAt, provisionedAt);
    }

    /** Nunca reportou heartbeat: o provisionamento é o instante de referência para o cálculo de atraso. */
    public Instant referenceInstantFor(Instant now) {
        return lastHeartbeatAt != null ? lastHeartbeatAt : provisionedAt;
    }

    public GatewayStatus computeStatus(Instant now, Duration delayedAfter, Duration offlineAfter) {
        Duration elapsed = Duration.between(referenceInstantFor(now), now);
        return GatewayStatus.fromElapsed(elapsed, delayedAfter, offlineAfter);
    }
}
