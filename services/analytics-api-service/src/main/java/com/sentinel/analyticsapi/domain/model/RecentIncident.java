package com.sentinel.analyticsapi.domain.model;

/**
 * RF03: um incidente recente com link opcional para a mídia associada. O
 * link é {@code null} quando o incidente não tem evidência de mídia
 * (ex.: {@code person.count} nunca gera mídia — ver decisão do edge-agent) ou
 * quando o media-service não pôde ser consultado (RNF01 — não bloquear o
 * dashboard por uma dependência de leitura de mídia indisponível).
 */
public record RecentIncident(IncidentSummary incident, String mediaViewUrl) {
}
