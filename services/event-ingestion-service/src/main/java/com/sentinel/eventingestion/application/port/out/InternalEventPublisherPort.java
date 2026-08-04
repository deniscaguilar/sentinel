package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.RawEvent;

/** RF04: publica o evento validado na fila interna consumida pelo correlation-enrichment-service. */
public interface InternalEventPublisherPort {

    void publish(RawEvent event);
}
