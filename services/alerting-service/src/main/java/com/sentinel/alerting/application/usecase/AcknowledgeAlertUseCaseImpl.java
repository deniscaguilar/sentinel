package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.in.AcknowledgeAlertUseCase;
import com.sentinel.alerting.application.port.out.AlertRepositoryPort;
import com.sentinel.alerting.domain.exception.AlertNotFoundException;
import com.sentinel.alerting.domain.model.Alert;

import java.time.Clock;
import java.util.UUID;

/** RF05: marca um alerta como reconhecido. */
public class AcknowledgeAlertUseCaseImpl implements AcknowledgeAlertUseCase {

    private final AlertRepositoryPort alertRepository;
    private final Clock clock;

    public AcknowledgeAlertUseCaseImpl(AlertRepositoryPort alertRepository, Clock clock) {
        this.alertRepository = alertRepository;
        this.clock = clock;
    }

    @Override
    public Alert acknowledge(UUID alertId, UUID acknowledgedBy) {
        Alert alert = alertRepository.findById(alertId).orElseThrow(() -> new AlertNotFoundException(alertId));
        Alert acknowledged = alert.acknowledge(clock.instant(), acknowledgedBy);
        return alertRepository.save(acknowledged);
    }
}
