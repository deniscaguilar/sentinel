package com.sentinel.correlationenrichment.infrastructure.web.controller;

import com.sentinel.correlationenrichment.application.port.in.FindIncidentUseCase;
import com.sentinel.correlationenrichment.application.port.in.ListIncidentsUseCase;
import com.sentinel.correlationenrichment.application.port.out.IncidentFilter;
import com.sentinel.correlationenrichment.domain.model.IncidentStatus;
import com.sentinel.correlationenrichment.infrastructure.web.dto.IncidentDetailResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.IncidentResponse;
import com.sentinel.correlationenrichment.infrastructure.web.dto.PagedResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** RF06: consulta de incidentes, consumido pelo analytics-api-service. */
@RestController
@RequestMapping("/api/v1/incidents")
public class IncidentController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ListIncidentsUseCase listIncidentsUseCase;
    private final FindIncidentUseCase findIncidentUseCase;

    public IncidentController(ListIncidentsUseCase listIncidentsUseCase, FindIncidentUseCase findIncidentUseCase) {
        this.listIncidentsUseCase = listIncidentsUseCase;
        this.findIncidentUseCase = findIncidentUseCase;
    }

    @GetMapping
    public PagedResponse<IncidentResponse> list(
            @RequestParam(name = "site_id", required = false) UUID siteId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        IncidentFilter filter = new IncidentFilter(siteId, parseStatus(status), from, to);
        return PagedResponse.from(listIncidentsUseCase.list(filter, page, size), IncidentResponse::from);
    }

    @GetMapping("/{id}")
    public ResponseEntity<IncidentDetailResponse> findById(@PathVariable UUID id) {
        return findIncidentUseCase.findById(id)
                .map(detail -> ResponseEntity.ok(IncidentDetailResponse.from(detail)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private static IncidentStatus parseStatus(String status) {
        if (status == null) {
            return null;
        }
        try {
            return IncidentStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("status desconhecido: " + status);
        }
    }
}
