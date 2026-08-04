package com.sentinel.analyticsapi.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * RF02: um ponto da série temporal de contagem de pessoas, derivado dos
 * incidentes {@code person.count} do correlation-enrichment-service —
 * {@code count} vem do campo {@code metadata.count} do evento mais recente
 * absorvido por aquele incidente (contrato definido pelo edge-agent, ver
 * specs/progress.md — Log de decisões, 03/08/2026 edge-agent RF02).
 */
public record PeopleFlowPoint(Instant timestamp, UUID cameraId, int count) {
}
