package com.sentinel.correlationenrichment.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Sem contexto Spring — cobre as regras de correlação/dedup (RF02/RF03) e elegibilidade de alerta (RF05). */
class IncidentTest {

    private static final Instant T0 = Instant.parse("2026-08-03T12:00:00Z");

    @Test
    void abreComUmEventoEStatusOpen() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.OBJECT_ABANDONED, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of("stationary_seconds", 5));

        assertThat(incident.eventCount()).isEqualTo(1);
        assertThat(incident.status()).isEqualTo(IncidentStatus.OPEN);
        assertThat(incident.firstEventAt()).isEqualTo(T0);
        assertThat(incident.lastEventAt()).isEqualTo(T0);
        assertThat(incident.isEligibleForAlert()).isTrue();
    }

    @Test
    void correlacionarIncrementaContagemEAtualizaUltimoEventoEMetadata() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.OBJECT_ABANDONED, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of("stationary_seconds", 5));

        Incident correlated = incident.correlate(T0.plusSeconds(10), Map.of("stationary_seconds", 15));

        assertThat(correlated.eventCount()).isEqualTo(2);
        assertThat(correlated.firstEventAt()).isEqualTo(T0);
        assertThat(correlated.lastEventAt()).isEqualTo(T0.plusSeconds(10));
        assertThat(correlated.metadata()).containsEntry("stationary_seconds", 15);
    }

    @Test
    void eventoDentroDaJanelaEhCorrelavel() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.PERSON_LOITERING, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of());

        assertThat(incident.isCorrelatable(T0.plusSeconds(29), Duration.ofSeconds(30))).isTrue();
    }

    @Test
    void eventoForaDaJanelaNaoEhCorrelavel() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.PERSON_LOITERING, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of());

        assertThat(incident.isCorrelatable(T0.plusSeconds(31), Duration.ofSeconds(30))).isFalse();
    }

    @Test
    void incidenteFechadoNuncaEhCorrelavel() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.PERSON_LOITERING, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of()).closed();

        assertThat(incident.isCorrelatable(T0.plusSeconds(1), Duration.ofSeconds(30))).isFalse();
    }

    @Test
    void incidenteJaAlertadoNaoEhElegivelNovamente() {
        Incident incident = Incident.open(UUID.randomUUID(), EventType.OBJECT_ABANDONED, UUID.randomUUID(), UUID.randomUUID(), T0, Map.of())
                .alerted(T0.plusSeconds(1));

        assertThat(incident.isEligibleForAlert()).isFalse();
    }
}
