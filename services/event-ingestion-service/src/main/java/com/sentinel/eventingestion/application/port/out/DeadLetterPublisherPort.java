package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.RejectedEvent;

/** RF05: envia o evento rejeitado para a fila de dead-letter, com o motivo da rejeição. */
public interface DeadLetterPublisherPort {

    void publish(RejectedEvent rejectedEvent);
}
