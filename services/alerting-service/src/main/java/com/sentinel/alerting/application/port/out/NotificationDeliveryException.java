package com.sentinel.alerting.application.port.out;

/** RNF02: sinaliza falha (transitória ou não) de um {@code NotificationSenderPort} — o usecase decide sobre retry/dead-letter. */
public class NotificationDeliveryException extends RuntimeException {

    public NotificationDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
