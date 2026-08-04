package com.sentinel.correlationenrichment.application.port.in;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

/** RF04/RNF01: ajusta a regra de um event_type (janela de dedup + limiar de alerta) sem redeploy. */
public interface UpdateRuleConfigUseCase {

    RuleConfig update(EventType eventType, RuleConfigUpdate command);
}
