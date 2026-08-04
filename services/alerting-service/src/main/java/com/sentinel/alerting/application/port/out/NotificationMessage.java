package com.sentinel.alerting.application.port.out;

/** RF03: mensagem já formatada para envio — cada {@code NotificationSenderPort} decide como entregá-la ao destinatário. */
public record NotificationMessage(String recipient, String subject, String body) {
}
