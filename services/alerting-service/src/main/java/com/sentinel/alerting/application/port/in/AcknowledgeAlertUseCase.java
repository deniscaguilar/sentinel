package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.domain.model.Alert;

import java.util.UUID;

/** RF05: marca um alerta como reconhecido, para rastreabilidade de resposta. */
public interface AcknowledgeAlertUseCase {

    Alert acknowledge(UUID alertId, UUID acknowledgedBy);
}
