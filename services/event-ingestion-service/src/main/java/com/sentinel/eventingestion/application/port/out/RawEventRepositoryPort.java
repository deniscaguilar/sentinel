package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.RawEvent;

import java.util.List;

public interface RawEventRepositoryPort {

    /** Idempotente — redelivery do mesmo {@code event_id} (SQS at-least-once) não duplica a linha. */
    RawEvent save(RawEvent event);

    List<RawEvent> search(RawEventFilter filter, int page, int size);

    long count(RawEventFilter filter);
}
