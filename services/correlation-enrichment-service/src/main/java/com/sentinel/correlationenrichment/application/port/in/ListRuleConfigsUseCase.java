package com.sentinel.correlationenrichment.application.port.in;

import com.sentinel.correlationenrichment.domain.model.RuleConfig;

import java.util.List;

/**
 * Visão efetiva das regras para todos os {@code event_type} conhecidos — inclui os
 * valores padrão (ver {@link RuleConfig#defaults}) para tipos sem linha em
 * {@code rule_configs}, já que é isso que {@code ProcessValidatedEventUseCaseImpl}
 * aplica em tempo de execução. Consumido pela tela de administração de regras do
 * dashboard (specs/11-dashboard-spec.md) para mostrar o estado atual antes de editar.
 */
public interface ListRuleConfigsUseCase {

    List<RuleConfig> listAll();
}
