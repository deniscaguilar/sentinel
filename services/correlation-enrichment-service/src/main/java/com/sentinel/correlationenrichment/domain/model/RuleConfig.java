package com.sentinel.correlationenrichment.domain.model;

import java.time.Duration;

/**
 * RF04/RNF01: regra configurável por {@code event_type}, ajustável via
 * {@code PATCH /api/v1/rules/{event_type}} sem redeploy.
 *
 * <p>{@code dedupWindow} controla RF02/RF03 (janela de correlação/dedup).
 * {@code minEventCount}/{@code metadataField}/{@code metadataMinValue}
 * controlam RF05 (quando um incidente vira alerta): o incidente precisa ter
 * pelo menos {@code minEventCount} eventos absorvidos e, se
 * {@code metadataField} estiver definido, o valor numérico desse campo na
 * metadata do evento mais recente do incidente precisa ser
 * {@code >= metadataMinValue} (ex.: {@code stationary_seconds > 120} do
 * exemplo do spec).
 */
public record RuleConfig(
        EventType eventType,
        Duration dedupWindow,
        int minEventCount,
        String metadataField,
        Double metadataMinValue) {

    private static final Duration DEFAULT_DEDUP_WINDOW = Duration.ofSeconds(30);
    private static final int DEFAULT_MIN_EVENT_COUNT = 1;

    /** Usado quando não há linha em {@code rule_configs} para o event_type (ver Log de decisões). */
    public static RuleConfig defaults(EventType eventType) {
        return new RuleConfig(eventType, DEFAULT_DEDUP_WINDOW, DEFAULT_MIN_EVENT_COUNT, null, null);
    }

    public boolean isSatisfiedBy(Incident incident) {
        if (incident.eventCount() < minEventCount) {
            return false;
        }
        if (metadataField == null) {
            return true;
        }
        Object rawValue = incident.metadata() != null ? incident.metadata().get(metadataField) : null;
        if (!(rawValue instanceof Number number)) {
            return false;
        }
        return number.doubleValue() >= metadataMinValue;
    }
}
