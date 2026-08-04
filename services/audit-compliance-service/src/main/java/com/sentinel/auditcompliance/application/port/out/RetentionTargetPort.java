package com.sentinel.auditcompliance.application.port.out;

import java.time.Instant;

/**
 * RF03/RF04: um alvo de retenção acionado por este serviço como "ponto único
 * de controle" (specs/10-audit-compliance-service-spec.md, Contexto de
 * negócio). Cada implementação corresponde a um {@code resourceType} de
 * {@code retention_policies} e delega a exclusão/inspeção real ao serviço
 * dono do dado (media-service, event-ingestion-service) — este serviço nunca
 * acessa a tabela de outro serviço diretamente (specs/00-overview.md).
 */
public interface RetentionTargetPort {

    /** Deve casar com {@code RetentionPolicy.resourceType()} da política que este alvo atende. */
    String resourceType();

    /** RF04: o que existe hoje neste alvo — contagem e item mais antigo. */
    RetentionInventory inspect();

    /** RF03: exclui tudo que for anterior a {@code cutoff}; retorna quantos registros foram excluídos. */
    int purgeOlderThan(Instant cutoff);
}
