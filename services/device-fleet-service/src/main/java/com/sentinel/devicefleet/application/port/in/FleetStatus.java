package com.sentinel.devicefleet.application.port.in;

/** RF03: contagem agregada de gateways por status. */
public record FleetStatus(long online, long delayed, long offline) {

    public long total() {
        return online + delayed + offline;
    }
}
