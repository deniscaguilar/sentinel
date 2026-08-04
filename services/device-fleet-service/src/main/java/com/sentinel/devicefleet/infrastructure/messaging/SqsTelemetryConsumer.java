package com.sentinel.devicefleet.infrastructure.messaging;

import com.sentinel.devicefleet.application.port.in.IngestTelemetryUseCase;
import com.sentinel.devicefleet.domain.model.HeartbeatSample;
import com.sentinel.devicefleet.infrastructure.config.SqsProperties;

import jakarta.annotation.PreDestroy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.DeleteMessageRequest;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageRequest;
import software.amazon.awssdk.services.sqs.model.ReceiveMessageResponse;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * RF02/RNF01: consome a fila para onde a regra do IoT Core roteia o tópico de
 * telemetria. Uma virtual thread por mensagem (Java 25) — necessário para não formar
 * fila de processamento com até 20.000 gateways enviando heartbeat periodicamente.
 * Ack manual: mensagem só é apagada após {@link IngestTelemetryUseCase#ingest}
 * retornar sem lançar exceção.
 */
@Component
public class SqsTelemetryConsumer {

    private static final Logger log = LoggerFactory.getLogger(SqsTelemetryConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final TelemetryEnvelopeParser envelopeParser;
    private final IngestTelemetryUseCase ingestTelemetryUseCase;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public SqsTelemetryConsumer(
            SqsClient sqsClient, SqsProperties properties, TelemetryEnvelopeParser envelopeParser,
            IngestTelemetryUseCase ingestTelemetryUseCase) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.envelopeParser = envelopeParser;
        this.ingestTelemetryUseCase = ingestTelemetryUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("sqs-telemetry-poller").start(this::pollLoop);
    }

    @PreDestroy
    void stopPolling() {
        running = false;
        if (pollerThread != null) {
            pollerThread.interrupt();
        }
        processingExecutor.shutdown();
    }

    private void pollLoop() {
        while (running) {
            try {
                ReceiveMessageResponse response = sqsClient.receiveMessage(ReceiveMessageRequest.builder()
                        .queueUrl(properties.telemetryInboundQueueUrl())
                        .maxNumberOfMessages(properties.pollMaxMessages())
                        .waitTimeSeconds(properties.pollWaitTimeSeconds())
                        .build());
                for (Message message : response.messages()) {
                    processingExecutor.submit(() -> handle(message));
                }
            } catch (RuntimeException e) {
                if (running) {
                    log.error("Falha ao consultar o SQS de telemetria — nova tentativa no próximo ciclo", e);
                }
            }
        }
    }

    private void handle(Message message) {
        try {
            HeartbeatSample sample = envelopeParser.parse(message.body());
            ingestTelemetryUseCase.ingest(sample);
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.telemetryInboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar telemetria — mensagem permanece na fila para reprocessamento", e);
        }
    }
}
