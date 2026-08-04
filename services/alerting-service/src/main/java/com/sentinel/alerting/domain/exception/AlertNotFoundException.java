package com.sentinel.alerting.domain.exception;

import java.util.UUID;

/** RF05: reconhecimento de um alerta inexistente. */
public class AlertNotFoundException extends RuntimeException {

    public AlertNotFoundException(UUID alertId) {
        super("Alerta não encontrado: " + alertId);
    }
}
