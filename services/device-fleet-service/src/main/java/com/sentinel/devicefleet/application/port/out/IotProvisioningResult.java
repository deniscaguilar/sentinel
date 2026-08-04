package com.sentinel.devicefleet.application.port.out;

/** RF01: material de registro emitido pela AWS IoT Device Management para um novo Thing. */
public record IotProvisioningResult(
        String thingName,
        String thingArn,
        String certificateArn,
        String certificatePem,
        String privateKeyPem,
        String iotEndpoint) {
}
