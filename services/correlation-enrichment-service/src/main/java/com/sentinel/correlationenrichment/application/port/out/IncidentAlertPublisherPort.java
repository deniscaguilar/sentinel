package com.sentinel.correlationenrichment.application.port.out;

import com.sentinel.correlationenrichment.domain.model.Incident;

/** RF05: publica um incidente que atingiu o critério de alerta (RuleConfig) para o alerting-service. */
public interface IncidentAlertPublisherPort {

    void publish(Incident incident);
}
