package com.sentinel.auditcompliance.infrastructure.messaging;

import com.sentinel.auditcompliance.application.port.in.RecordAuditEventUseCase;
import com.sentinel.auditcompliance.domain.model.AuditLogEntry;
import com.sentinel.auditcompliance.infrastructure.config.SqsProperties;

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
 * RF01: consome a fila {@code audit-inbound}, onde os demais serviços
 * publicam eventos de auditoria de forma assíncrona — RNF explícito nas
 * Integrações do spec ("nenhum serviço deve falhar uma operação porque a
 * auditoria está fora do ar") já é atendido pela própria natureza
 * fire-and-forget do SQS: um produtor só precisa conseguir publicar na fila,
 * nunca espera este consumidor. Ack manual (mesmo padrão do
 * event-ingestion-service/alerting-service, virtual threads por mensagem,
 * Java 25): a mensagem só é apagada após {@link RecordAuditEventUseCase#record}
 * retornar sem lançar exceção.
 */
@Component
public class AuditEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditEventConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final RecordAuditEventUseCase recordAuditEventUseCase;
    private final AuditEventEnvelopeParser parser;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public AuditEventConsumer(
            SqsClient sqsClient, SqsProperties properties, RecordAuditEventUseCase recordAuditEventUseCase,
            AuditEventEnvelopeParser parser) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.recordAuditEventUseCase = recordAuditEventUseCase;
        this.parser = parser;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("audit-inbound-poller").start(this::pollLoop);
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
                    log.error("Falha ao consultar a fila audit-inbound — nova tentativa no próximo ciclo", e);
                }
            }
        }
    }

    private void handle(Message message) {
        try {
            AuditLogEntry entry = parser.parse(message.body());
            recordAuditEventUseCase.record(entry);
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.inboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar evento de auditoria — mensagem permanece na fila para reprocessamento", e);
        }
    }
}
