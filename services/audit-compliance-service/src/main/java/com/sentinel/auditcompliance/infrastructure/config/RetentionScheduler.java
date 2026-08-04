package com.sentinel.auditcompliance.infrastructure.config;

import com.sentinel.auditcompliance.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.auditcompliance.application.port.in.ApplyRetentionPolicyUseCase.RetentionRunResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/** RF03: dispara periodicamente a aplicação da política de retenção. */
@Component
class RetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(RetentionScheduler.class);

    private final ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase;

    RetentionScheduler(ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase) {
        this.applyRetentionPolicyUseCase = applyRetentionPolicyUseCase;
    }

    @Scheduled(fixedDelayString = "${sentinel.audit.retention.check-interval}")
    void run() {
        List<RetentionRunResult> results = applyRetentionPolicyUseCase.apply();
        for (RetentionRunResult result : results) {
            if (result.recordsPurged() > 0) {
                log.info("Retenção aplicada para '{}': {} registro(s) excluído(s).",
                        result.resourceType(), result.recordsPurged());
            }
        }
    }
}
