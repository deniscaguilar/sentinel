package com.sentinel.media.infrastructure.config;

import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase.RetentionResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** RF04: dispara periodicamente a aplicação da política de retenção. */
@Component
class RetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(RetentionScheduler.class);

    private final ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase;

    RetentionScheduler(ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase) {
        this.applyRetentionPolicyUseCase = applyRetentionPolicyUseCase;
    }

    @Scheduled(fixedDelayString = "${sentinel.media.retention.check-interval}")
    void run() {
        RetentionResult result = applyRetentionPolicyUseCase.applyRetentionPolicy();
        if (result.transitionedToArchival() > 0 || result.deleted() > 0) {
            log.info(
                    "Retenção de mídia aplicada: {} arquivo(s) movido(s) para armazenamento arquival, {} excluído(s).",
                    result.transitionedToArchival(), result.deleted());
        }
    }
}
