package com.sentinel.alerting.application.port.out;

import com.sentinel.alerting.domain.model.Alert;

/** RNF02: publica na fila de dead-letter um alerta cujo envio falhou persistentemente (após esgotar as tentativas de retry). */
public interface AlertDeadLetterPublisherPort {

    void publish(Alert failedAlert, String reason);
}
