package com.sentinel.correlationenrichment.infrastructure.config;

import com.sentinel.correlationenrichment.application.port.in.CloseStaleIncidentsUseCase;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** RF03: fecha periodicamente incidentes OPEN sem novos eventos correlatos dentro da janela de dedup do seu tipo. */
@Component
class IncidentMaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(IncidentMaintenanceScheduler.class);

    private final CloseStaleIncidentsUseCase closeStaleIncidentsUseCase;

    IncidentMaintenanceScheduler(CloseStaleIncidentsUseCase closeStaleIncidentsUseCase) {
        this.closeStaleIncidentsUseCase = closeStaleIncidentsUseCase;
    }

    @Scheduled(fixedDelayString = "${sentinel.correlation.maintenance.check-interval}")
    void run() {
        int closed = closeStaleIncidentsUseCase.closeStale();
        if (closed > 0) {
            log.info("{} incidente(s) fechado(s) por inatividade dentro da janela de dedup.", closed);
        }
    }
}
