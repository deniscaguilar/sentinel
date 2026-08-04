package com.sentinel.auditcompliance.infrastructure.messaging;

import com.sentinel.auditcompliance.domain.model.AuditLogEntry;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * RF01: interpreta a mensagem da fila {@code audit-inbound}. Contrato definido
 * nesta sessão (nenhum outro serviço deste projeto ainda publica nesta fila —
 * ver specs/progress.md, Log de decisões): {actor_user_id (opcional, nulo para
 * ações do sistema), action, resource_type, resource_id (opcional), details
 * (objeto livre, opcional), occurred_at}. Um payload malformado é tratado como
 * falha de processamento (mensagem permanece na fila), não como rejeição de
 * negócio — este serviço não tem um modelo de dead-letter próprio (diferente
 * do event-ingestion-service/alerting-service), pois RF01 não o exige.
 */
@Component
class AuditEventEnvelopeParser {

    private final ObjectMapper objectMapper;

    AuditEventEnvelopeParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    AuditLogEntry parse(String rawPayload) {
        JsonNode root = objectMapper.readTree(rawPayload);

        return AuditLogEntry.newEntry(
                optionalUuid(root, "actor_user_id"),
                requiredText(root, "action"),
                requiredText(root, "resource_type"),
                optionalText(root, "resource_id"),
                detailsOf(root),
                Instant.parse(requiredText(root, "occurred_at")));
    }

    private String detailsOf(JsonNode root) {
        JsonNode detailsNode = root.get("details");
        if (detailsNode == null || detailsNode.isNull()) {
            return null;
        }
        return detailsNode.toString();
    }

    private static UUID optionalUuid(JsonNode root, String field) {
        String text = optionalText(root, field);
        return text != null ? UUID.fromString(text) : null;
    }

    private static String optionalText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        return node == null || node.isNull() ? null : node.asText();
    }

    private static String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("campo obrigatório ausente no evento de auditoria: " + field);
        }
        return node.asText();
    }
}
