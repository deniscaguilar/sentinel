package com.sentinel.correlationenrichment.domain.model;

import java.util.Arrays;
import java.util.Optional;

/** Valores de {@code event_type} do envelope padrão (ver specs/00-overview.md). */
public enum EventType {

    OBJECT_ABANDONED("object.abandoned"),
    PERSON_COUNT("person.count"),
    PERSON_LOITERING("person.loitering"),
    RESTRICTED_AREA_BREACH("restricted_area.breach"),
    DEVICE_USAGE_DETECTED("device_usage.detected"),
    QUEUE_DETECTED("queue.detected");

    private final String wireValue;

    EventType(String wireValue) {
        this.wireValue = wireValue;
    }

    public String wireValue() {
        return wireValue;
    }

    public static Optional<EventType> fromWireValue(String value) {
        return Arrays.stream(values()).filter(type -> type.wireValue.equals(value)).findFirst();
    }
}
