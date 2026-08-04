package com.sentinel.auditcompliance.application.port.out;

/**
 * O serviço alvo de um {@link RetentionTargetPort} (media-service,
 * event-ingestion-service) não respondeu (timeout/conexão recusada/5xx). O
 * job de retenção (RF03) captura esta exceção por {@code resourceType} e
 * segue para os demais — uma falha pontual não deve impedir a aplicação da
 * política nos demais tipos de recurso.
 */
public class RetentionTargetUnavailableException extends RuntimeException {

    public RetentionTargetUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
