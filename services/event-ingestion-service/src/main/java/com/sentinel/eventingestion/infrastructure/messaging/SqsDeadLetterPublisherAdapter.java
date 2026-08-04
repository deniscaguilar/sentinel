package com.sentinel.eventingestion.infrastructure.messaging;

import com.sentinel.eventingestion.application.port.out.DeadLetterPublisherPort;
import com.sentinel.eventingestion.domain.model.RejectedEvent;
import com.sentinel.eventingestion.infrastructure.config.SqsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** RF05: envia o evento rejeitado, com o motivo, para a fila de dead-letter. */
@Component
class SqsDeadLetterPublisherAdapter implements DeadLetterPublisherPort {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    SqsDeadLetterPublisherAdapter(SqsClient sqsClient, SqsProperties properties, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(RejectedEvent rejectedEvent) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("id", rejectedEvent.id().toString());
        node.put("original_payload", rejectedEvent.payload());
        node.put("reason", rejectedEvent.reason());
        node.put("received_at", rejectedEvent.receivedAt().toString());

        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(properties.deadLetterQueueUrl())
                .messageBody(objectMapper.writeValueAsString(node))
                .build());
    }
}
