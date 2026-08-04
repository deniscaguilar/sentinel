package com.sentinel.correlationenrichment.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** RF04: cobre a avaliação do limiar de alerta configurável, incluindo o exemplo do spec (stationary_seconds > 120). */
class RuleConfigTest {

    private static final Instant NOW = Instant.parse("2026-08-03T12:00:00Z");

    @Test
    void satisfeitaQuandoCampoDeMetadataAtingeOMinimo() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        Incident incident = incidentWithMetadata(Map.of("stationary_seconds", 121));

        assertThat(rule.isSatisfiedBy(incident)).isTrue();
    }

    @Test
    void naoSatisfeitaQuandoCampoDeMetadataAbaixoDoMinimo() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        Incident incident = incidentWithMetadata(Map.of("stationary_seconds", 90));

        assertThat(rule.isSatisfiedBy(incident)).isFalse();
    }

    @Test
    void naoSatisfeitaQuandoCampoDeMetadataAusente() {
        RuleConfig rule = new RuleConfig(EventType.OBJECT_ABANDONED, Duration.ofSeconds(30), 1, "stationary_seconds", 120.0);
        Incident incident = incidentWithMetadata(Map.of());

        assertThat(rule.isSatisfiedBy(incident)).isFalse();
    }

    @Test
    void satisfeitaApenasPorContagemMinimaQuandoSemCampoDeMetadata() {
        RuleConfig rule = new RuleConfig(EventType.RESTRICTED_AREA_BREACH, Duration.ofSeconds(10), 1, null, null);
        Incident incident = incidentWithMetadata(Map.of());

        assertThat(rule.isSatisfiedBy(incident)).isTrue();
    }

    @Test
    void naoSatisfeitaQuandoContagemMinimaNaoFoiAtingida() {
        RuleConfig rule = new RuleConfig(EventType.RESTRICTED_AREA_BREACH, Duration.ofSeconds(10), 3, null, null);
        Incident incident = incidentWithMetadata(Map.of());

        assertThat(rule.isSatisfiedBy(incident)).isFalse();
    }

    @Test
    void regraPadraoUsadaQuandoNaoHaConfiguracaoParaOEventType() {
        RuleConfig rule = RuleConfig.defaults(EventType.QUEUE_DETECTED);

        assertThat(rule.dedupWindow()).isEqualTo(Duration.ofSeconds(30));
        assertThat(rule.minEventCount()).isEqualTo(1);
        assertThat(rule.metadataField()).isNull();
    }

    private static Incident incidentWithMetadata(Map<String, Object> metadata) {
        return Incident.open(UUID.randomUUID(), EventType.OBJECT_ABANDONED, UUID.randomUUID(), UUID.randomUUID(), NOW, metadata);
    }
}
