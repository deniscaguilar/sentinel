package com.sentinel.devicefleet.application.port.out;

import java.util.UUID;

/** RF04: publica no tópico MQTT de comandos do gateway ({@code .../commands}). */
public interface IotCommandPublisherPort {

    /** @throws CommandPublishException se a publicação falhar. */
    void publishModelUpdateCommand(UUID gatewayId, UUID siteId, UUID rolloutId, String targetModelVersion);
}
