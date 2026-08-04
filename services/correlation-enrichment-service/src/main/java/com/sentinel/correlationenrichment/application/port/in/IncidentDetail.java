package com.sentinel.correlationenrichment.application.port.in;

import com.sentinel.correlationenrichment.domain.model.Incident;

import java.util.List;
import java.util.UUID;

/** RF06/critério de aceite: expõe o incidente junto dos eventos que o originaram. */
public record IncidentDetail(Incident incident, List<UUID> eventIds) {
}
