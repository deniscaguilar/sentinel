package com.sentinel.correlationenrichment.infrastructure.messaging;

import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;

import org.springframework.stereotype.Component;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * RF01: interpreta o envelope padrão (specs/00-overview.md) recebido do
 * event-ingestion-service. Diferente daquele serviço (RF02 de lá já validou o
 * schema), aqui só extraímos os campos necessários para correlação — um
 * payload malformado é tratado como falha de processamento (mensagem
 * permanece na fila, RNF02), não como rejeição de negócio.
 */
@Component
class EventEnvelopeParser {

    private final ObjectMapper objectMapper;

    EventEnvelopeParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    ValidatedEvent parse(String rawPayload) {
        JsonNode root = objectMapper.readTree(rawPayload);

        EventType eventType = EventType.fromWireValue(requiredText(root, "event_type"))
                .orElseThrow(() -> new IllegalArgumentException("event_type desconhecido: " + requiredText(root, "event_type")));

        return new ValidatedEvent(
                UUID.fromString(requiredText(root, "event_id")),
                eventType,
                UUID.fromString(requiredText(root, "site_id")),
                UUID.fromString(requiredText(root, "camera_id")),
                Instant.parse(requiredText(root, "detected_at")),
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
            throw new IllegalArgumentException("campo obrigatório ausente no envelope: " + field);
        }
        return node.asText();
    }
}
