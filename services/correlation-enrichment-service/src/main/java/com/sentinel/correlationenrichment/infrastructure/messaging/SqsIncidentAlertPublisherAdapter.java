package com.sentinel.correlationenrichment.infrastructure.messaging;

import com.sentinel.correlationenrichment.application.port.out.IncidentAlertPublisherPort;
import com.sentinel.correlationenrichment.domain.model.Incident;
import com.sentinel.correlationenrichment.infrastructure.config.SqsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/**
 * RF05: publica o incidente alertável na fila consumida pelo alerting-service
 * ({@code alerting-inbound}, ver specs/07-alerting-service-spec.md — "Entrada:
 * fila de incidentes do correlation-enrichment-service"). Contrato definido
 * nesta sessão (o spec do alerting-service não detalha o shape da mensagem);
 * revisitar quando aquele serviço for implementado.
 */
@Component
class SqsIncidentAlertPublisherAdapter implements IncidentAlertPublisherPort {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    SqsIncidentAlertPublisherAdapter(SqsClient sqsClient, SqsProperties properties, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(Incident incident) {
        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(properties.outboundQueueUrl())
                .messageBody(toJson(incident))
                .build());
    }

    private String toJson(Incident incident) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("incident_id", incident.id().toString());
        node.put("incident_type", incident.incidentType().wireValue());
        node.put("site_id", incident.siteId().toString());
        node.put("camera_id", incident.cameraId().toString());
        node.put("first_event_at", incident.firstEventAt().toString());
        node.put("last_event_at", incident.lastEventAt().toString());
        node.put("event_count", incident.eventCount());
        node.set("metadata", objectMapper.valueToTree(incident.metadata()));
        return objectMapper.writeValueAsString(node);
    }
}
