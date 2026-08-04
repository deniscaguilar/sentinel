package com.sentinel.devicefleet.infrastructure.messaging;

import com.sentinel.devicefleet.domain.model.HeartbeatSample;

import org.springframework.stereotype.Component;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * RF02: interpreta a mensagem do tópico MQTT de heartbeat ({@code
 * sites/{site_id}/gateways/{gateway_id}/telemetry}), roteada via regra do IoT Core
 * para a fila de telemetria. Contrato definido nesta sessão: {@code {gateway_id,
 * cpu_pct, gpu_pct, fps, cameras_connected, timestamp}}. "uptime", citado na redação
 * de RF02, não tem coluna correspondente no Modelo de dados do spec ({@code
 * heartbeats}) — não é persistido (ver specs/progress.md, Log de decisões).
 */
@Component
class TelemetryEnvelopeParser {

    private final ObjectMapper objectMapper;

    TelemetryEnvelopeParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    HeartbeatSample parse(String rawPayload) {
        JsonNode root = objectMapper.readTree(rawPayload);
        return new HeartbeatSample(
                null,
                UUID.fromString(requiredText(root, "gateway_id")),
                decimalOrNull(root, "cpu_pct"),
                decimalOrNull(root, "gpu_pct"),
                decimalOrNull(root, "fps"),
                intOrNull(root, "cameras_connected"),
                Instant.parse(requiredText(root, "timestamp")));
    }

    private static String requiredText(JsonNode root, String field) {
        JsonNode node = root.get(field);
        if (node == null || node.isNull()) {
            throw new IllegalArgumentException("campo obrigatório ausente na telemetria: " + field);
        }
        return node.asText();
    }

    private static BigDecimal decimalOrNull(JsonNode root, String field) {
        JsonNode node = root.get(field);
        return node == null || node.isNull() ? null : new BigDecimal(node.asText());
    }

    private static Integer intOrNull(JsonNode root, String field) {
        JsonNode node = root.get(field);
        return node == null || node.isNull() ? null : node.asInt();
    }
}
