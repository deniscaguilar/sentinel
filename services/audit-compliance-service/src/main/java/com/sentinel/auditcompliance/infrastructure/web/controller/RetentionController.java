package com.sentinel.auditcompliance.infrastructure.web.controller;

import com.sentinel.auditcompliance.application.port.in.GetRetentionReportUseCase;
import com.sentinel.auditcompliance.application.port.in.UpdateRetentionPolicyUseCase;
import com.sentinel.auditcompliance.infrastructure.web.dto.RetentionPolicyResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.RetentionReportItemResponse;
import com.sentinel.auditcompliance.infrastructure.web.dto.UpdateRetentionPolicyRequest;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** RF03/RF04: configuração da política de retenção e relatório de conformidade. */
@RestController
@RequestMapping("/api/v1/audit")
public class RetentionController {

    private final GetRetentionReportUseCase getRetentionReportUseCase;
    private final UpdateRetentionPolicyUseCase updateRetentionPolicyUseCase;

    public RetentionController(
            GetRetentionReportUseCase getRetentionReportUseCase,
            UpdateRetentionPolicyUseCase updateRetentionPolicyUseCase) {
        this.getRetentionReportUseCase = getRetentionReportUseCase;
        this.updateRetentionPolicyUseCase = updateRetentionPolicyUseCase;
    }

    @GetMapping("/retention-report")
    public List<RetentionReportItemResponse> retentionReport() {
        return getRetentionReportUseCase.generateReport().stream().map(RetentionReportItemResponse::from).toList();
    }

    @PatchMapping("/retention-policies/{resourceType}")
    public RetentionPolicyResponse updateRetentionPolicy(
            @PathVariable String resourceType, @Valid @RequestBody UpdateRetentionPolicyRequest request) {
        return RetentionPolicyResponse.from(
                updateRetentionPolicyUseCase.updatePolicy(resourceType, request.retentionDays()));
    }
}
