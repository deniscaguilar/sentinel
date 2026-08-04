package com.sentinel.analyticsapi.domain.exception;

/**
 * Um serviço consultado por este agregador (correlation-enrichment-service,
 * alerting-service ou media-service) não pôde ser alcançado (timeout, conexão
 * recusada, 5xx) — distinto de "dado não encontrado", que não é um erro.
 */
public class UpstreamServiceUnavailableException extends RuntimeException {

    public UpstreamServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
