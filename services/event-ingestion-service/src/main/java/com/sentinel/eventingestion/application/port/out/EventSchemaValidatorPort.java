package com.sentinel.eventingestion.application.port.out;

import java.time.Instant;

/**
 * RF02: valida o payload bruto contra o JSON Schema do envelope padrão e
 * contra o schema específico do {@code event_type}, e monta o {@link
 * com.sentinel.eventingestion.domain.model.RawEvent} correspondente quando
 * válido.
 */
public interface EventSchemaValidatorPort {

    EnvelopeValidationResult validate(String rawPayload, Instant receivedAt);
}
