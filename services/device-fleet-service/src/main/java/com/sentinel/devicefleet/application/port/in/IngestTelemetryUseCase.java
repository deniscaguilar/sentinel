package com.sentinel.devicefleet.application.port.in;

import com.sentinel.devicefleet.domain.model.HeartbeatSample;

/**
 * RF02: processa uma amostra de telemetria recebida do tópico MQTT de heartbeat. O
 * parsing do payload bruto acontece na infraestrutura (adapter do consumidor) — o
 * usecase já recebe um {@link HeartbeatSample} (id nulo, ainda não persistido).
 */
public interface IngestTelemetryUseCase {

    void ingest(HeartbeatSample sample);
}
