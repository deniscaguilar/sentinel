package com.sentinel.devicefleet.infrastructure.messaging;

import com.sentinel.devicefleet.application.port.in.ConfirmRolloutApplicationUseCase;
import com.sentinel.devicefleet.application.port.in.RolloutAck;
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

/** RNF02: consome a fila de confirmação de rollout. Mesmo padrão de polling do {@link SqsTelemetryConsumer}. */
@Component
public class SqsRolloutAckConsumer {

    private static final Logger log = LoggerFactory.getLogger(SqsRolloutAckConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final RolloutAckEnvelopeParser envelopeParser;
    private final ConfirmRolloutApplicationUseCase confirmRolloutApplicationUseCase;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public SqsRolloutAckConsumer(
            SqsClient sqsClient, SqsProperties properties, RolloutAckEnvelopeParser envelopeParser,
            ConfirmRolloutApplicationUseCase confirmRolloutApplicationUseCase) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.envelopeParser = envelopeParser;
        this.confirmRolloutApplicationUseCase = confirmRolloutApplicationUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("sqs-rollout-ack-poller").start(this::pollLoop);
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
                        .queueUrl(properties.rolloutAckInboundQueueUrl())
                        .maxNumberOfMessages(properties.pollMaxMessages())
                        .waitTimeSeconds(properties.pollWaitTimeSeconds())
                        .build());
                for (Message message : response.messages()) {
                    processingExecutor.submit(() -> handle(message));
                }
            } catch (RuntimeException e) {
                if (running) {
                    log.error("Falha ao consultar o SQS de confirmação de rollout — nova tentativa no próximo ciclo", e);
                }
            }
        }
    }

    private void handle(Message message) {
        try {
            RolloutAck ack = envelopeParser.parse(message.body());
            confirmRolloutApplicationUseCase.confirm(ack);
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.rolloutAckInboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar confirmação de rollout — mensagem permanece na fila para reprocessamento", e);
        }
    }
}
