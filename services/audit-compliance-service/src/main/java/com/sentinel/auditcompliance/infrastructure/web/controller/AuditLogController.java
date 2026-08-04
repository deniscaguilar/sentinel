package com.sentinel.auditcompliance.infrastructure.web.controller;

import com.sentinel.auditcompliance.application.port.in.SearchAuditLogUseCase;
import com.sentinel.auditcompliance.application.port.out.AuditLogFilter;
import com.sentinel.auditcompliance.infrastructure.web.dto.AuditLogEntryResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.PagedResponse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** RF02: consulta da trilha de auditoria, filtrável por usuário/ação/período. */
@RestController
@RequestMapping("/api/v1/audit/log")
public class AuditLogController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final SearchAuditLogUseCase searchAuditLogUseCase;

    public AuditLogController(SearchAuditLogUseCase searchAuditLogUseCase) {
        this.searchAuditLogUseCase = searchAuditLogUseCase;
    }

    @GetMapping
    public PagedResponse<AuditLogEntryResponse> search(
            @RequestParam(required = false) UUID actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        AuditLogFilter filter = new AuditLogFilter(actor, action, from, to);
        return PagedResponse.from(searchAuditLogUseCase.search(filter, page, size), AuditLogEntryResponse::from);
    }
}
