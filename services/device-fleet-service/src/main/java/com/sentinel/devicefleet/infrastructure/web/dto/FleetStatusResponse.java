package com.sentinel.devicefleet.infrastructure.web.dto;

import com.sentinel.devicefleet.application.port.in.FleetStatus;

public record FleetStatusResponse(long online, long delayed, long offline, long total) {

    public static FleetStatusResponse from(FleetStatus status) {
        return new FleetStatusResponse(status.online(), status.delayed(), status.offline(), status.total());
    }
}
