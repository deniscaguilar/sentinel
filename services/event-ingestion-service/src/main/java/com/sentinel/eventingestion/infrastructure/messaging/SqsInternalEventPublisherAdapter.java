package com.sentinel.eventingestion.infrastructure.messaging;

import com.sentinel.eventingestion.application.port.out.InternalEventPublisherPort;
import com.sentinel.eventingestion.domain.model.RawEvent;
import com.sentinel.eventingestion.infrastructure.config.SqsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** RF04: republica o evento validado, no formato do envelope padrão, na fila interna do correlation-enrichment-service. */
@Component
class SqsInternalEventPublisherAdapter implements InternalEventPublisherPort {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    SqsInternalEventPublisherAdapter(SqsClient sqsClient, SqsProperties properties, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(RawEvent event) {
        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(properties.internalQueueUrl())
                .messageBody(toEnvelopeJson(event))
                .build());
    }

    private String toEnvelopeJson(RawEvent event) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("schema_version", event.schemaVersion());
        node.put("event_id", event.id().toString());
        node.put("event_type", event.eventType().wireValue());
        node.put("site_id", event.siteId().toString());
        node.put("camera_id", event.cameraId().toString());
        node.put("gateway_id", event.gatewayId().toString());
        node.put("detected_at", event.detectedAt().toString());
        node.put("received_at", event.receivedAt().toString());
        node.put("confidence", event.confidence());
        node.set("metadata", objectMapper.readTree(event.metadata()));
        if (event.mediaRef() != null) {
            node.put("media_ref", event.mediaRef());
        } else {
            node.putNull("media_ref");
        }
        return objectMapper.writeValueAsString(node);
    }
}
