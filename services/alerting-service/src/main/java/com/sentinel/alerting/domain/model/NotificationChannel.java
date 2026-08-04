package com.sentinel.alerting.domain.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * RF03: canal de envio de uma notificação. Só {@link #EMAIL} tem um
 * {@code NotificationSenderPort} implementado nesta sessão (piloto) —
 * {@link #WEBHOOK} e {@link #SMS} já existem aqui para que uma regra possa
 * referenciá-los sem mudar este enum quando forem implementados (fora de
 * escopo do piloto, ver spec).
 */
public enum NotificationChannel {

    EMAIL("email"),
    WEBHOOK("webhook"),
    SMS("sms");

    private final String wireValue;

    NotificationChannel(String wireValue) {
        this.wireValue = wireValue;
    }

    public String wireValue() {
        return wireValue;
    }

    public static Optional<NotificationChannel> fromWireValue(String value) {
        return Arrays.stream(values()).filter(channel -> channel.wireValue.equals(value)).findFirst();
    }
}
