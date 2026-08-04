package com.sentinel.correlationenrichment.application.port.in;

/** RF03: fecha incidentes OPEN que não receberam nenhum evento correlato dentro da janela de dedup do seu tipo. */
public interface CloseStaleIncidentsUseCase {

    int closeStale();
}
