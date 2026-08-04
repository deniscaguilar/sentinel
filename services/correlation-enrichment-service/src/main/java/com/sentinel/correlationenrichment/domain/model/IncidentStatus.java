package com.sentinel.correlationenrichment.domain.model;

/**
 * {@code OPEN}: ainda pode absorver novos eventos correlatos (RF03) dentro da
 * janela de dedup configurada (RF02/RNF01). {@code CLOSED}: nenhum evento novo
 * chegou dentro da janela — o incidente não cresce mais.
 */
public enum IncidentStatus {
    OPEN,
    CLOSED
}
