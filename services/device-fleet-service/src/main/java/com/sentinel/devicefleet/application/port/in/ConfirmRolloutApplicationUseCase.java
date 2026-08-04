package com.sentinel.devicefleet.application.port.in;

/** RNF02: processa a confirmação (aplicado/falhou) enviada pelo gateway via tópico MQTT de ack. */
public interface ConfirmRolloutApplicationUseCase {

    void confirm(RolloutAck ack);
}
