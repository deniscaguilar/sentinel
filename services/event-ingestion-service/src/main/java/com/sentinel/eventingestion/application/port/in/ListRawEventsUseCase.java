package com.sentinel.eventingestion.application.port.in;

import com.sentinel.eventingestion.application.port.out.RawEventFilter;
import com.sentinel.eventingestion.domain.model.RawEvent;

/** RF06: consulta de eventos brutos recentes (uso interno/debug). */
public interface ListRawEventsUseCase {

    PagedResult<RawEvent> list(RawEventFilter filter, int page, int size);
}
