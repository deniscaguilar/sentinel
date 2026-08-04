package com.sentinel.correlationenrichment.application.port.in;

import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;

/** RF01-RF05: correlaciona/deduplica um evento validado em um incidente e publica alerta quando elegível. */
public interface ProcessValidatedEventUseCase {

    void process(ValidatedEvent event);
}
