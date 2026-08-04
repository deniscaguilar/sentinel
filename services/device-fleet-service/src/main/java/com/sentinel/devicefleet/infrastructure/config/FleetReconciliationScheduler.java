package com.sentinel.devicefleet.infrastructure.config;

import com.sentinel.devicefleet.application.port.in.ReconcileGatewayStatusUseCase;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** RF03/RF05: dispara periodicamente a reconciliação de status da frota. */
@Component
class FleetReconciliationScheduler {

    private final ReconcileGatewayStatusUseCase reconcileGatewayStatusUseCase;

    FleetReconciliationScheduler(ReconcileGatewayStatusUseCase reconcileGatewayStatusUseCase) {
        this.reconcileGatewayStatusUseCase = reconcileGatewayStatusUseCase;
    }

    @Scheduled(fixedDelayString = "${sentinel.fleet.heartbeat.reconcile-interval}")
    void run() {
        reconcileGatewayStatusUseCase.reconcile();
    }
}
