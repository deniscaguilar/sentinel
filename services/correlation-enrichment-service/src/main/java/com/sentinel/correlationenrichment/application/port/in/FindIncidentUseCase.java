package com.sentinel.correlationenrichment.application.port.in;

import java.util.Optional;
import java.util.UUID;

/** RF06: {@code GET /api/v1/incidents/{id}}. */
public interface FindIncidentUseCase {

    Optional<IncidentDetail> findById(UUID id);
}
