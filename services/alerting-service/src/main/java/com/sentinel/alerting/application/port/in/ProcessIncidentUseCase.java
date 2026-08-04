package com.sentinel.alerting.application.port.in;

import com.sentinel.alerting.domain.model.IncidentAlert;

/** RF01-RF03: recebe um incidente alertável, determina destinatário(s) e envia a notificação. */
public interface ProcessIncidentUseCase {

    void process(IncidentAlert incident);
}
