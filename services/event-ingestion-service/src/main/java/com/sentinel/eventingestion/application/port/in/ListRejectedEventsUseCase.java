package com.sentinel.eventingestion.application.port.in;

import com.sentinel.eventingestion.domain.model.RejectedEvent;

/** RF06: consulta de eventos rejeitados (debug de schema). */
public interface ListRejectedEventsUseCase {

    PagedResult<RejectedEvent> list(int page, int size);
}
