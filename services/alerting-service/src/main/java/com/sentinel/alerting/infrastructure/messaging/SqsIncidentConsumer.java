package com.sentinel.alerting.infrastructure.messaging;

import com.sentinel.alerting.application.port.in.ProcessIncidentUseCase;
import com.sentinel.alerting.domain.model.IncidentAlert;
import com.sentinel.alerting.infrastructure.config.SqsProperties;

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
 * RF01: consome a fila de incidentes alertáveis publicada pelo
 * correlation-enrichment-service ({@code alerting-inbound}). RNF01/RNF02:
 * cada mensagem é processada em uma virtual thread própria — um envio lento
 * ou com retry (ver ProcessIncidentUseCaseImpl) não atrasa nem bloqueia o
 * processamento de outros incidentes. Ack manual: a mensagem só é apagada
 * depois que {@link ProcessIncidentUseCase#process} retorna sem lançar
 * exceção — falhas de envio já são tratadas dentro do usecase (persistidas
 * como FAILED + dead-letter) e nunca propagam até aqui; uma exceção neste
 * nível representa falha de processamento (ex.: mensagem malformada) e deixa
 * a mensagem para reprocessamento após o visibility timeout. Mesmo padrão do
 * SqsCorrelationEventConsumer do correlation-enrichment-service.
 */
@Component
public class SqsIncidentConsumer {

    private static final Logger log = LoggerFactory.getLogger(SqsIncidentConsumer.class);

    private final SqsClient sqsClient;
    private final SqsProperties properties;
    private final IncidentAlertEnvelopeParser envelopeParser;
    private final ProcessIncidentUseCase processIncidentUseCase;
    private final ExecutorService processingExecutor = Executors.newVirtualThreadPerTaskExecutor();
    private volatile boolean running = true;
    private Thread pollerThread;

    public SqsIncidentConsumer(
            SqsClient sqsClient,
            SqsProperties properties,
            IncidentAlertEnvelopeParser envelopeParser,
            ProcessIncidentUseCase processIncidentUseCase) {
        this.sqsClient = sqsClient;
        this.properties = properties;
        this.envelopeParser = envelopeParser;
        this.processIncidentUseCase = processIncidentUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    void startPolling() {
        pollerThread = Thread.ofVirtual().name("sqs-incident-poller").start(this::pollLoop);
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
            IncidentAlert incident = envelopeParser.parse(message.body());
            processIncidentUseCase.process(incident);
            sqsClient.deleteMessage(DeleteMessageRequest.builder()
                    .queueUrl(properties.inboundQueueUrl())
                    .receiptHandle(message.receiptHandle())
                    .build());
        } catch (RuntimeException e) {
            log.error("Falha ao processar incidente — mensagem permanece na fila para reprocessamento (RNF02)", e);
        }
    }
}
