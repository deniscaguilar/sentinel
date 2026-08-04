package com.sentinel.eventingestion.application.usecase;

import com.sentinel.eventingestion.application.port.in.IngestEventUseCase;
import com.sentinel.eventingestion.application.port.out.CameraValidationOutcome;
import com.sentinel.eventingestion.application.port.out.CameraValidationPort;
import com.sentinel.eventingestion.application.port.out.DeadLetterPublisherPort;
import com.sentinel.eventingestion.application.port.out.EnvelopeValidationResult;
import com.sentinel.eventingestion.application.port.out.EventSchemaValidatorPort;
import com.sentinel.eventingestion.application.port.out.InternalEventPublisherPort;
import com.sentinel.eventingestion.application.port.out.RawEventRepositoryPort;
import com.sentinel.eventingestion.application.port.out.RejectedEventRepositoryPort;
import com.sentinel.eventingestion.domain.model.RawEvent;
import com.sentinel.eventingestion.domain.model.RejectedEvent;

import java.time.Clock;
import java.util.UUID;

public class IngestEventUseCaseImpl implements IngestEventUseCase {

    private final EventSchemaValidatorPort schemaValidator;
    private final CameraValidationPort cameraValidator;
    private final RawEventRepositoryPort rawEventRepository;
    private final RejectedEventRepositoryPort rejectedEventRepository;
    private final InternalEventPublisherPort internalPublisher;
    private final DeadLetterPublisherPort deadLetterPublisher;
    private final Clock clock;

    public IngestEventUseCaseImpl(
            EventSchemaValidatorPort schemaValidator,
            CameraValidationPort cameraValidator,
            RawEventRepositoryPort rawEventRepository,
            RejectedEventRepositoryPort rejectedEventRepository,
            InternalEventPublisherPort internalPublisher,
            DeadLetterPublisherPort deadLetterPublisher,
            Clock clock) {
        this.schemaValidator = schemaValidator;
        this.cameraValidator = cameraValidator;
        this.rawEventRepository = rawEventRepository;
        this.rejectedEventRepository = rejectedEventRepository;
        this.internalPublisher = internalPublisher;
        this.deadLetterPublisher = deadLetterPublisher;
        this.clock = clock;
    }

    @Override
    public void ingest(String rawPayload) {
        EnvelopeValidationResult schemaResult = schemaValidator.validate(rawPayload, clock.instant());
        if (!schemaResult.isValid()) {
            reject(rawPayload, schemaResult.rejectionReason());
            return;
        }

        RawEvent event = schemaResult.event();
        CameraValidationOutcome cameraOutcome = cameraValidator.validate(event.cameraId());
        if (!cameraOutcome.valid()) {
            reject(rawPayload, "camera_id desconhecida: " + event.cameraId());
            return;
        }
        if (!cameraOutcome.active()) {
            reject(rawPayload, "camera_id inativa: " + event.cameraId());
            return;
        }

        RawEvent saved = rawEventRepository.save(event);
        internalPublisher.publish(saved);
    }

    private void reject(String rawPayload, String reason) {
        RejectedEvent rejectedEvent = new RejectedEvent(UUID.randomUUID(), rawPayload, reason, clock.instant());
        RejectedEvent saved = rejectedEventRepository.save(rejectedEvent);
        deadLetterPublisher.publish(saved);
    }
}
