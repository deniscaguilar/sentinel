package com.sentinel.devicefleet.application.port.out;

/** Falha de infraestrutura ao chamar o camera-management-service (RF01) — ver {@link GatewayValidationPort}. */
public class GatewayValidationUnavailableException extends RuntimeException {

    public GatewayValidationUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
