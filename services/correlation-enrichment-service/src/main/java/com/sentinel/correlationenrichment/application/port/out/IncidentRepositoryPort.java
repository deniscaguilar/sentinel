package com.sentinel.correlationenrichment.application.port.out;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.Incident;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IncidentRepositoryPort {

    /**
     * RF02/RF03: correlaciona o evento a um incidente OPEN existente do mesmo tipo/site/câmera
     * (via {@link Incident#isCorrelatable}, usando {@code rule.dedupWindow()}) ou abre um novo, e
     * vincula o evento a ele (incident_events) — tudo atomicamente. É uma única operação de port
     * (não um find seguido de um save separados) porque mensagens do mesmo tipo/site/câmera podem
     * ser processadas por mensagens SQS concorrentes (virtual threads paralelas, RNF02); ler o
     * incidente mais recente e decidir se correlaciona precisa acontecer sob lock, senão duas
     * mensagens concorrentes podem ler o mesmo estado e uma sobrescrever o incremento da outra
     * (lost update) — ver Log de decisões.
     */
    Incident correlate(ValidatedEvent event, RuleConfig rule);

    /** Persiste o incidente sem vincular um novo evento — usado para gravar {@code alertedAt}/{@code status}. */
    Incident save(Incident incident);

    Optional<Incident> findById(UUID id);

    List<UUID> findLinkedEventIds(UUID incidentId);

    List<Incident> search(IncidentFilter filter, int page, int size);

    long count(IncidentFilter filter);

    /** RF03: fecha incidentes OPEN do tipo informado cujo último evento é anterior a {@code cutoff}. Retorna quantos foram fechados. */
    int closeStale(EventType type, Instant cutoff);
}
