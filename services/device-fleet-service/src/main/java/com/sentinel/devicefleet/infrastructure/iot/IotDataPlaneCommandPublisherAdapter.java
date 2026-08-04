package com.sentinel.devicefleet.infrastructure.iot;

import com.sentinel.devicefleet.application.port.out.CommandPublishException;
import com.sentinel.devicefleet.application.port.out.IotCommandPublisherPort;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.iotdataplane.IotDataPlaneClient;
import software.amazon.awssdk.services.iotdataplane.model.PublishRequest;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/** RF04: publica o comando de atualização de modelo no tópico MQTT de comandos do gateway. */
@Component
class IotDataPlaneCommandPublisherAdapter implements IotCommandPublisherPort {

    private static final int QOS_AT_LEAST_ONCE = 1;

    private final IotDataPlaneClient iotDataPlaneClient;
    private final ObjectMapper objectMapper;

    IotDataPlaneCommandPublisherAdapter(IotDataPlaneClient iotDataPlaneClient, ObjectMapper objectMapper) {
        this.iotDataPlaneClient = iotDataPlaneClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publishModelUpdateCommand(UUID gatewayId, UUID siteId, UUID rolloutId, String targetModelVersion) {
        String topic = "sites/%s/gateways/%s/commands".formatted(siteId, gatewayId);
        try {
            iotDataPlaneClient.publish(PublishRequest.builder()
                    .topic(topic)
                    .qos(QOS_AT_LEAST_ONCE)
                    .payload(SdkBytes.fromByteArray(toJson(rolloutId, targetModelVersion).getBytes(StandardCharsets.UTF_8)))
                    .build());
        } catch (RuntimeException e) {
            throw new CommandPublishException("Falha ao publicar comando de atualização de modelo em " + topic, e);
        }
    }

    private String toJson(UUID rolloutId, String targetModelVersion) {
        ObjectNode node = objectMapper.createObjectNode();
        node.put("command", "update_model");
        node.put("rollout_id", rolloutId.toString());
        node.put("target_model_version", targetModelVersion);
        return objectMapper.writeValueAsString(node);
    }
}
