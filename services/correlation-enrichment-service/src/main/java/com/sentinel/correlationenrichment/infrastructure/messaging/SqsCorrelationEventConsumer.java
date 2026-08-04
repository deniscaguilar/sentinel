package com.sentinel.correlationenrichment.infrastructure.messaging;

import com.sentinel.correlationenrichment.application.port.in.ProcessValidatedEventUseCase;
import com.sentinel.correlationenrichment.domain.model.ValidatedEvent;
import com.sentinel.correlationenrichment.infrastructure.config.SqsProperties;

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
 * RF01: consome o SQS interno publicado pelo event-ingestion-service
 * ({@code correlation-enrichment-inbound}). RNF02: cada mensagem é processada
 * em uma virtual thread própria — uma correlação lenta (ex.: contenção no
 * banco) não bloqueia o processamento das demais mensagens nem, por extensão,
 * a fila de ingestão a montante (que já está desacoplada via SQS). Ack manual:
 * a mensagem só é apagada após {@link ProcessValidatedEventUseCase#process}
 * retornar sem lançar exceção; uma falha deixa a mensagem para reprocessamento
 * após o visibility timeout. Mesmo padrão do SqsEventConsumer do
 * event-ingestion-service.
 */
@Component
public class SqsCorrelationEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(SqsCorrelationEventConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final EventEnvelopeParser envelopeParser;
    private final ProcessValidatedEventUseCase processValidatedEventUseCase;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public SqsCorrelationEventConsumer(
            SqsClient sqsClient,
            SqsProperties properties,
            EventEnvelopeParser envelopeParser,
            ProcessValidatedEventUseCase processValidatedEventUseCase) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.envelopeParser = envelopeParser;
        this.processValidatedEventUseCase = processValidatedEventUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("sqs-correlation-poller").start(this::pollLoop);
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
            ValidatedEvent event = envelopeParser.parse(message.body());
            processValidatedEventUseCase.process(event);
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.inboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar evento — mensagem permanece na fila para reprocessamento (RNF02)", e);
        }
    }
}
