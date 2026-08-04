package com.sentinel.auditcompliance.domain.exception;

/** RF03: política de retenção configurada com um {@code retentionDays} inválido. */
public class InvalidRetentionPolicyException extends RuntimeException {

    public InvalidRetentionPolicyException(String message) {
        super(message);
    }
}
