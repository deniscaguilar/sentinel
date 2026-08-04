package com.sentinel.eventingestion.application.port.out;

import com.sentinel.eventingestion.domain.model.RawEvent;

/** Resultado de {@link EventSchemaValidatorPort#validate} — RF02. */
public record EnvelopeValidationResult(RawEvent event, String rejectionReason) {

    public static EnvelopeValidationResult valid(RawEvent event) {
        return new EnvelopeValidationResult(event, null);
    }

    public static EnvelopeValidationResult invalid(String reason) {
        return new EnvelopeValidationResult(null, reason);
    }

    public boolean isValid() {
        return rejectionReason == null;
    }
}
