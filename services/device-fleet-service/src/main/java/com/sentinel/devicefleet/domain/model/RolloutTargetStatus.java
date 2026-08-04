package com.sentinel.devicefleet.domain.model;

/**
 * RNF02: distingue "enviei o comando" (SENT) de "o gateway confirmou que aplicou"
 * (APPLIED) — a confirmação de aplicação é o critério de sucesso do rollout, não o envio.
 */
public enum RolloutTargetStatus {
    PENDING,
    SENT,
    APPLIED,
    FAILED
}
