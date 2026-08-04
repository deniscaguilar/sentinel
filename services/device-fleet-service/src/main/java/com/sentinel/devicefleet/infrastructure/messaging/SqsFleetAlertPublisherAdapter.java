package com.sentinel.devicefleet.infrastructure.messaging;

import com.sentinel.devicefleet.application.port.out.FleetAlertPublisherPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.infrastructure.config.SqsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.time.Instant;
import java.util.UUID;

/**
 * RF05: publica um alerta de gateway offline na fila de entrada do alerting-service
 * ({@code alerting-inbound}), no contrato definido pelo correlation-enrichment-service
 * (ver specs/progress.md, Log de decisões, 03/08/2026): {@code {incident_id,
 * incident_type, site_id, camera_id, first_event_at, last_event_at, event_count,
 * metadata}}. {@code camera_id} é obrigatório nesse contrato (o parser do
 * alerting-service rejeita a mensagem sem ele — IncidentAlertEnvelopeParser) mas não
 * se aplica a um alerta de gateway; usa-se o UUID nulo (todos zeros) como sentinela de
 * "não aplicável" (decisão desta sessão). {@code incident_type =
 * "device.gateway_offline"} precisa de uma {@code notification_rule} cadastrada no
 * alerting-service (site_id + esse tipo) para de fato gerar uma notificação — nenhuma
 * regra é criada automaticamente por este serviço.
 */
@Component
class SqsFleetAlertPublisherAdapter implements FleetAlertPublisherPort {

    private static final String INCIDENT_TYPE = "device.gateway_offline";
    private static final UUID NOT_APPLICABLE_CAMERA_ID = new UUID(0L, 0L);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    SqsFleetAlertPublisherAdapter(SqsClient sqsClient, SqsProperties properties, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishGatewayOffline(Gateway gateway, Instant detectedAt) {
        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(properties.alertingOutboundQueueUrl())
                .messageBody(toJson(gateway, detectedAt))
                .build());
    }

    private String toJson(Gateway gateway, Instant detectedAt) {
        Instant firstEventAt = gateway.referenceInstantFor(detectedAt);
        ObjectNode node = objectMapper.createObjectNode();
        node.put("incident_id", UUID.randomUUID().toString());
        node.put("incident_type", INCIDENT_TYPE);
        node.put("site_id", gateway.siteId().toString());
        node.put("camera_id", NOT_APPLICABLE_CAMERA_ID.toString());
        node.put("first_event_at", firstEventAt.toString());
        node.put("last_event_at", detectedAt.toString());
        node.put("event_count", 1);
        ObjectNode metadata = node.putObject("metadata");
        metadata.put("gateway_id", gateway.id().toString());
        metadata.put("iot_thing_name", gateway.iotThingName());
        if (gateway.lastHeartbeatAt() != null) {
            metadata.put("last_heartbeat_at", gateway.lastHeartbeatAt().toString());
        }
        return objectMapper.writeValueAsString(node);
    }
}
