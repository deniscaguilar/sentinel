package com.sentinel.alerting.infrastructure.web.controller;

import com.sentinel.alerting.application.port.in.AcknowledgeAlertUseCase;
import com.sentinel.alerting.application.port.in.ListAlertsUseCase;
import com.sentinel.alerting.application.port.out.AlertFilter;
import com.sentinel.alerting.domain.model.Alert;
import com.sentinel.alerting.domain.model.AlertStatus;
import com.sentinel.alerting.infrastructure.web.dto.AlertResponse;
import com.sentinel.alerting.infrastructure.web.dto.PagedResponse;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** RF04/RF05: histórico de alertas enviados e reconhecimento, consumido pelo analytics-api-service. */
@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ListAlertsUseCase listAlertsUseCase;
    private final AcknowledgeAlertUseCase acknowledgeAlertUseCase;

    public AlertController(ListAlertsUseCase listAlertsUseCase, AcknowledgeAlertUseCase acknowledgeAlertUseCase) {
        this.listAlertsUseCase = listAlertsUseCase;
        this.acknowledgeAlertUseCase = acknowledgeAlertUseCase;
    }

    @GetMapping
    public PagedResponse<AlertResponse> list(
            @RequestParam(name = "site_id", required = false) UUID siteId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        AlertFilter filter = new AlertFilter(siteId, parseStatus(status), from, to);
        return PagedResponse.from(listAlertsUseCase.list(filter, page, size), AlertResponse::from);
    }

    @PatchMapping("/{id}/acknowledge")
    public AlertResponse acknowledge(@PathVariable UUID id, Authentication authentication) {
        UUID acknowledgedBy = UUID.fromString(authentication.getName());
        Alert acknowledged = acknowledgeAlertUseCase.acknowledge(id, acknowledgedBy);
        return AlertResponse.from(acknowledged);
    }

    private static AlertStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }
        try {
            return AlertStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("status desconhecido: " + status);
        }
    }
}
