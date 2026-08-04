package com.sentinel.eventingestion.infrastructure.web.controller;

import com.sentinel.eventingestion.application.port.in.ListRawEventsUseCase;
import com.sentinel.eventingestion.application.port.in.ListRejectedEventsUseCase;
import com.sentinel.eventingestion.application.port.out.RawEventFilter;
import com.sentinel.eventingestion.domain.model.EventType;
import com.sentinel.eventingestion.infrastructure.web.dto.PagedResponse;
import com.sentinel.eventingestion.infrastructure.web.dto.RawEventResponse;
import com.sentinel.eventingestion.infrastructure.web.dto.RejectedEventResponse;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/** RF06: consulta de eventos brutos recentes (uso interno/debug). */
@RestController
@RequestMapping("/api/v1/events")
public class EventController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final ListRawEventsUseCase listRawEventsUseCase;
    private final ListRejectedEventsUseCase listRejectedEventsUseCase;

    public EventController(
            ListRawEventsUseCase listRawEventsUseCase, ListRejectedEventsUseCase listRejectedEventsUseCase) {
        this.listRawEventsUseCase = listRawEventsUseCase;
        this.listRejectedEventsUseCase = listRejectedEventsUseCase;
    }

    @GetMapping
    public PagedResponse<RawEventResponse> list(
            @RequestParam(name = "site_id", required = false) UUID siteId,
            @RequestParam(name = "camera_id", required = false) UUID cameraId,
            @RequestParam(name = "event_type", required = false) String eventType,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        RawEventFilter filter = new RawEventFilter(siteId, cameraId, parseEventType(eventType), from, to);
        return PagedResponse.from(listRawEventsUseCase.list(filter, page, size), RawEventResponse::from);
    }

    @GetMapping("/rejected")
    public PagedResponse<RejectedEventResponse> listRejected(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(listRejectedEventsUseCase.list(page, size), RejectedEventResponse::from);
    }

    private static EventType parseEventType(String eventType) {
        if (eventType == null) {
            return null;
        }
        return EventType.fromWireValue(eventType)
                .orElseThrow(() -> new IllegalArgumentException("event_type desconhecido: " + eventType));
    }
}
