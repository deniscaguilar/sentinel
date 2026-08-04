package com.sentinel.devicefleet.application.port.out;

/** RF04: falha ao publicar um comando MQTT para um gateway (ex.: IoT Data Plane indisponível). */
public class CommandPublishException extends RuntimeException {

    public CommandPublishException(String message, Throwable cause) {
        super(message, cause);
    }
}
