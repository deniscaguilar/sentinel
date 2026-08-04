package com.sentinel.devicefleet.application.usecase;

import com.sentinel.devicefleet.application.port.in.IngestTelemetryUseCase;
import com.sentinel.devicefleet.application.port.out.GatewayRepositoryPort;
import com.sentinel.devicefleet.application.port.out.HeartbeatRepositoryPort;
import com.sentinel.devicefleet.domain.model.Gateway;
import com.sentinel.devicefleet.domain.model.HeartbeatSample;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

/**
 * RF02: persiste a amostra e traz o gateway de volta a ONLINE. Telemetria de um
 * gateway_id desconhecido (nunca provisionado via RF01, ou removido) é descartada com
 * log — não é uma falha de infraestrutura, então não deve manter a mensagem SQS em
 * reprocessamento indefinido (RNF02 do event-ingestion-service não se aplica aqui:
 * decisão desta sessão).
 */
public class IngestTelemetryUseCaseImpl implements IngestTelemetryUseCase {

    private static final Logger log = LoggerFactory.getLogger(IngestTelemetryUseCaseImpl.class);

    private final GatewayRepositoryPort gatewayRepository;
    private final HeartbeatRepositoryPort heartbeatRepository;

    public IngestTelemetryUseCaseImpl(GatewayRepositoryPort gatewayRepository, HeartbeatRepositoryPort heartbeatRepository) {
        this.gatewayRepository = gatewayRepository;
        this.heartbeatRepository = heartbeatRepository;
    }

    @Override
    public void ingest(HeartbeatSample sample) {
        Optional<Gateway> gateway = gatewayRepository.findById(sample.gatewayId());
        if (gateway.isEmpty()) {
            log.warn("Telemetria recebida de gateway não provisionado ({}) — descartada", sample.gatewayId());
            return;
        }

        heartbeatRepository.save(sample);
        gatewayRepository.save(gateway.get().withHeartbeat(sample.receivedAt()));
    }
}
