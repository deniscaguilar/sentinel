package com.sentinel.correlationenrichment.application.port.in;

import java.time.Duration;

/**
 * Comando de {@code PATCH /api/v1/rules/{event_type}} (RF04/RNF01) —
 * substitui a regra inteira (janela de dedup + limiar de alerta), sem
 * merge parcial. {@code metadataField}/{@code metadataMinValue} são
 * opcionais (ambos nulos = alerta baseado só em {@code minEventCount}).
 */
public record RuleConfigUpdate(Duration dedupWindow, int minEventCount, String metadataField, Double metadataMinValue) {
}
