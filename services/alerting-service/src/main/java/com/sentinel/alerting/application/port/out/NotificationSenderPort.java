package com.sentinel.alerting.application.port.out;

import com.sentinel.alerting.domain.model.NotificationChannel;

/**
 * RF03: contrato de envio por canal — desenhado para que webhook/SMS (fora de
 * escopo do piloto) sejam adicionados como novas implementações desta
 * interface, sem mudar {@link com.sentinel.alerting.application.port.in.ProcessIncidentUseCase}
 * nem o restante do serviço. O usecase resolve a implementação certa por
 * {@link #channel()} (ver UseCaseConfig, que monta o mapa a partir de todos os
 * beans Spring que implementam esta interface).
 */
public interface NotificationSenderPort {

    NotificationChannel channel();

    /** @throws NotificationDeliveryException se o envio falhar — o usecase decide sobre retry/dead-letter (RNF02). */
    void send(NotificationMessage message);
}
