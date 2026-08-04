package com.sentinel.alerting.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * RF02: destinatário(s) configurável(is) por site/tipo de incidente, sem
 * hardcode. {@code incidentType} é texto livre (não um enum fechado neste
 * serviço) porque o conjunto de {@code event_type}/{@code incident_type} é
 * definido a montante (specs/00-overview.md, specs/06-correlation-enrichment-service-spec.md)
 * — este serviço não precisa validar contra uma lista fechada para rotear notificações.
 */
public record NotificationRule(UUID id, UUID siteId, String incidentType, NotificationChannel channel, List<String> recipients) {
}
