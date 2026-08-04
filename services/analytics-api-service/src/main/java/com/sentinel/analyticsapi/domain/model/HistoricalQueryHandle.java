package com.sentinel.analyticsapi.domain.model;

/**
 * RF05/RNF01: retornado imediatamente ao iniciar uma consulta histórica — o
 * frontend consulta o resultado depois via {@code queryExecutionId}, tratando
 * a consulta como "carregando relatório", não como chamada síncrona rápida.
 */
public record HistoricalQueryHandle(String queryExecutionId, QueryState state) {
}
