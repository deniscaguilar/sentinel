package com.sentinel.eventingestion.infrastructure.messaging;

import com.sentinel.eventingestion.application.port.in.IngestEventUseCase;
import com.sentinel.eventingestion.infrastructure.config.SqsProperties;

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
 * RF01: consome o SQS de entrada (para onde a regra do IoT Core roteia os
 * eventos publicados pelo edge-agent). RNF02: ack manual — a mensagem só é
 * apagada da fila após {@link IngestEventUseCase#ingest} retornar sem lançar
 * exceção (evento persistido, com sucesso ou como rejeitado); uma falha de
 * infraestrutura deixa a mensagem na fila para reprocessamento após o
 * visibility timeout. Usa uma virtual thread dedicada para o long-polling e
 * um executor de virtual threads por mensagem para processar em paralelo sem
 * bloquear threads de plataforma (Java 25).
 */
@Component
public class SqsEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SqsEventConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final IngestEventUseCase ingestEventUseCase;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public SqsEventConsumer(SqsClient sqsClient, SqsProperties properties, IngestEventUseCase ingestEventUseCase) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.ingestEventUseCase = ingestEventUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("sqs-inbound-poller").start(this::pollLoop);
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
                        .queueUrl(properties.inboundQueueUrl())
                        .maxNumberOfMessages(properties.pollMaxMessages())
                        .waitTimeSeconds(properties.pollWaitTimeSeconds())
                        .build());
                for (Message message : response.messages()) {
                    processingExecutor.submit(() -> handle(message));
                }
            } catch (RuntimeException e) {
                if (running) {
                    log.error("Falha ao consultar o SQS de entrada — nova tentativa no próximo ciclo", e);
                }
            }
        }
    }

    private void handle(Message message) {
        try {
            ingestEventUseCase.ingest(message.body());
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.inboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar evento — mensagem permanece na fila para reprocessamento (RNF02)", e);
        }
    }
}
