package com.sentinel.alerting.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * RF03/RF04: registro de uma tentativa de notificação para um único
 * destinatário — o schema (specs/07-alerting-service-spec.md) modela
 * {@code recipient} como coluna singular, então N destinatários de uma mesma
 * regra (RF02) geram N linhas, uma por destinatário.
 */
public record Alert(
        UUID id,
        UUID incidentId,
        UUID siteId,
        NotificationChannel channel,
        String recipient,
        AlertStatus status,
        Instant sentAt,
        Instant acknowledgedAt,
        UUID acknowledgedBy) {

    public static Alert sent(UUID id, UUID incidentId, UUID siteId, NotificationChannel channel, String recipient, Instant sentAt) {
        return new Alert(id, incidentId, siteId, channel, recipient, AlertStatus.SENT, sentAt, null, null);
    }

    public static Alert failed(UUID id, UUID incidentId, UUID siteId, NotificationChannel channel, String recipient) {
        return new Alert(id, incidentId, siteId, channel, recipient, AlertStatus.FAILED, null, null, null);
    }

    /** RF05: marca o alerta como reconhecido, para rastreabilidade de resposta. */
    public Alert acknowledge(Instant when, UUID by) {
        return new Alert(id, incidentId, siteId, channel, recipient, status, sentAt, when, by);
    }

    public boolean isAcknowledged() {
        return acknowledgedAt != null;
    }
}
