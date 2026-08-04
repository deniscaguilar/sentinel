package com.sentinel.devicefleet.application.port.in;

/**
 * RF03/RF05: recalcula o status (online/atrasada/offline) de todos os gateways com
 * base no último heartbeat e dispara o alerta de offline (RF05) na transição para
 * OFFLINE. Chamado periodicamente por um scheduler.
 */
public interface ReconcileGatewayStatusUseCase {

    void reconcile();
}
