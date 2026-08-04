package com.sentinel.devicefleet.application.port.out;

/** RF01: registra um novo Thing (gateway) na AWS IoT Device Management, com certificado X.509. */
public interface IotDeviceRegistryPort {

    IotProvisioningResult provision(String thingName);
}
