package com.sentinel.correlationenrichment.infrastructure.web.controller;

import com.sentinel.correlationenrichment.application.port.in.ListRuleConfigsUseCase;
import com.sentinel.correlationenrichment.application.port.in.RuleConfigUpdate;
import com.sentinel.correlationenrichment.application.port.in.UpdateRuleConfigUseCase;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;
import com.sentinel.correlationenrichment.infrastructure.web.dto.RuleConfigResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.UpdateRuleConfigRequest;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.util.List;

/** RF04/RNF01: ajusta a regra de um event_type (janela de dedup + limiar de alerta) sem redeploy. */
@RestController
@RequestMapping("/api/v1/rules")
public class RuleConfigController {

    private final UpdateRuleConfigUseCase updateRuleConfigUseCase;
    private final ListRuleConfigsUseCase listRuleConfigsUseCase;

    public RuleConfigController(
            UpdateRuleConfigUseCase updateRuleConfigUseCase, ListRuleConfigsUseCase listRuleConfigsUseCase) {
        this.updateRuleConfigUseCase = updateRuleConfigUseCase;
        this.listRuleConfigsUseCase = listRuleConfigsUseCase;
    }

    /** Visão efetiva de todos os event_type conhecidos (com defaults para quem não tem linha em rule_configs). */
    @GetMapping
    public List<RuleConfigResponse> list() {
        return listRuleConfigsUseCase.listAll().stream().map(RuleConfigResponse::from).toList();
    }

    @PatchMapping("/{event_type}")
    public RuleConfigResponse update(@PathVariable("event_type") String eventTypeParam, @Valid @RequestBody UpdateRuleConfigRequest request) {
        EventType eventType = EventType.fromWireValue(eventTypeParam)
                .orElseThrow(() -> new IllegalArgumentException("event_type desconhecido: " + eventTypeParam));

        RuleConfigUpdate command = new RuleConfigUpdate(
                Duration.ofSeconds(request.dedupWindowSeconds()),
                request.minEventCount(),
                request.metadataField(),
                request.metadataMinValue());

        RuleConfig updated = updateRuleConfigUseCase.update(eventType, command);
        return RuleConfigResponse.from(updated);
    }
}
