package com.sentinel.eventingestion.infrastructure.config;

import com.sentinel.eventingestion.application.port.in.IngestEventUseCase;
import com.sentinel.eventingestion.application.port.in.ListRawEventsUseCase;
import com.sentinel.eventingestion.application.port.in.ListRejectedEventsUseCase;
import com.sentinel.eventingestion.application.port.out.CameraValidationPort;
import com.sentinel.eventingestion.application.port.out.DeadLetterPublisherPort;
import com.sentinel.eventingestion.application.port.out.EventSchemaValidatorPort;
import com.sentinel.eventingestion.application.port.out.InternalEventPublisherPort;
import com.sentinel.eventingestion.application.port.out.RawEventRepositoryPort;
import com.sentinel.eventingestion.application.port.out.RejectedEventRepositoryPort;
import com.sentinel.eventingestion.application.usecase.IngestEventUseCaseImpl;
import com.sentinel.eventingestion.application.usecase.ListRawEventsUseCaseImpl;
import com.sentinel.eventingestion.application.usecase.ListRejectedEventsUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações
 * Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public IngestEventUseCase ingestEventUseCase(
            EventSchemaValidatorPort schemaValidator,
            CameraValidationPort cameraValidator,
            RawEventRepositoryPort rawEventRepository,
            RejectedEventRepositoryPort rejectedEventRepository,
            InternalEventPublisherPort internalPublisher,
            DeadLetterPublisherPort deadLetterPublisher,
            Clock clock) {
        return new IngestEventUseCaseImpl(
                schemaValidator, cameraValidator, rawEventRepository, rejectedEventRepository,
                internalPublisher, deadLetterPublisher, clock);
    }

    @Bean
    public ListRawEventsUseCase listRawEventsUseCase(RawEventRepositoryPort rawEventRepository) {
        return new ListRawEventsUseCaseImpl(rawEventRepository);
    }

    @Bean
    public ListRejectedEventsUseCase listRejectedEventsUseCase(RejectedEventRepositoryPort rejectedEventRepository) {
        return new ListRejectedEventsUseCaseImpl(rejectedEventRepository);
    }
}
