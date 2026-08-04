package com.sentinel.devicefleet.infrastructure.messaging;

import com.sentinel.devicefleet.application.port.in.RolloutAck;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

/**
 * RNF02: interpreta o ack do gateway no tópico MQTT {@code .../commands/ack}
 * (extensão do spec — apenas {@code .../commands} está listado; sem um tópico de
 * volta o gateway não teria como "confirmar que aplicou", exigido por RNF02; roteado
 * via regra do IoT Core para a fila de confirmação de rollout). Contrato definido
 * nesta sessão: {@code {rollout_id, gateway_id, status: "applied"|"failed",
 * applied_model_version, failure_reason, confirmed_at}}.
 */
@Component
class RolloutAckEnvelopeParser {

    private static final String STATUS_APPLIED = "applied";

    private final ObjectMapper objectMapper;

    RolloutAckEnvelopeParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    RolloutAck parse(String rawPayload) {
        JsonNode root = objectMapper.readTree(rawPayload);
        boolean applied = STATUS_APPLIED.equalsIgnoreCase(requiredText(root, "status"));
        return new RolloutAck(
                UUID.fromString(requiredText(root, "rollout_id")),
                UUID.fromString(requiredText(root, "gateway_id")),
                applied,
                textOrNull(root, "applied_model_version"),
                textOrNull(root, "failure_reason"),
                Instant.parse(requiredText(root, "confirmed_at")));
    }

    private static String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("campo obrigatório ausente no ack de rollout: " + field);
        }
        return node.asText();
    }

    private static String textOrNull(JsonNode root, String field) {
        JsonNode node = root.get(field);
        return node == null || node.isNull() ? null : node.asText();
    }
}
