package com.sentinel.alerting.infrastructure.messaging;

import com.sentinel.alerting.application.port.out.AlertDeadLetterPublisherPort;
import com.sentinel.alerting.domain.model.Alert;
import com.sentinel.alerting.infrastructure.config.SqsProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** RNF02: publica na fila de dead-letter um alerta cujo envio esgotou as tentativas de retry. */
@Component
class SqsAlertDeadLetterPublisherAdapter implements AlertDeadLetterPublisherPort {

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final ObjectMapper objectMapper;

    SqsAlertDeadLetterPublisherAdapter(SqsClient sqsClient, SqsProperties properties, ObjectMapper objectMapper) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(Alert failedAlert, String reason) {
        sqsClient.sendMessage(SendMessageRequest.builder()
                .queueUrl(properties.deadLetterQueueUrl())
                .messageBody(toJson(failedAlert, reason))
                .build());
    }

    private String toJson(Alert alert, String reason) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("alert_id", alert.id().toString());
        node.put("incident_id", alert.incidentId().toString());
        node.put("site_id", alert.siteId().toString());
        node.put("channel", alert.channel().wireValue());
        node.put("recipient", alert.recipient());
        node.put("reason", reason);
        return objectMapper.writeValueAsString(node);
    }
}
