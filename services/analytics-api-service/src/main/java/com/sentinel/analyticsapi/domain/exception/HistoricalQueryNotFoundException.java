package com.sentinel.analyticsapi.domain.exception;

/** RF05: consulta a um {@code queryExecutionId} que não existe (ou já expirou no Athena). */
public class HistoricalQueryNotFoundException extends RuntimeException {

    public HistoricalQueryNotFoundException(String queryExecutionId) {
        super("Consulta histórica não encontrada: " + queryExecutionId);
    }
}
