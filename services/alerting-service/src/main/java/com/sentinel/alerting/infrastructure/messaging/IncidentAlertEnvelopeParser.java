package com.sentinel.alerting.infrastructure.messaging;

import com.sentinel.alerting.domain.model.IncidentAlert;

import org.springframework.stereotype.Component;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF01: interpreta a mensagem da fila {@code alerting-inbound}, no contrato definido pelo
 * correlation-enrichment-service (ver specs/progress.md, Log de decisões, 03/08/2026):
 * {incident_id, incident_type, site_id, camera_id, first_event_at, last_event_at, event_count,
 * metadata}. Um payload malformado é tratado como falha de processamento (mensagem permanece na
 * fila, RNF02), não como rejeição de negócio.
 */
@Component
class IncidentAlertEnvelopeParser {

    private final ObjectMapper objectMapper;

    IncidentAlertEnvelopeParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    IncidentAlert parse(String rawPayload) {
        JsonNode root = objectMapper.readTree(rawPayload);

        return new IncidentAlert(
                UUID.fromString(requiredText(root, "incident_id")),
                requiredText(root, "incident_type"),
                UUID.fromString(requiredText(root, "site_id")),
                UUID.fromString(requiredText(root, "camera_id")),
                Instant.parse(requiredText(root, "first_event_at")),
                Instant.parse(requiredText(root, "last_event_at")),
                requiredInt(root, "event_count"),
                metadataOf(root));
    }

    private Map<String, Object> metadataOf(JsonNode root) {
        JsonNode metadataNode = root.get("metadata");
        if (metadataNode == null || metadataNode.isNull()) {
            return Map.of();
        }
        return objectMapper.convertValue(metadataNode, new TypeReference<Map<String, Object>>() {
        });
    }

    private static String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("campo obrigatório ausente na mensagem de incidente: " + field);
        }
        return node.asText();
    }

    private static int requiredInt(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("campo obrigatório ausente na mensagem de incidente: " + field);
        }
        return node.asInt();
    }
}
