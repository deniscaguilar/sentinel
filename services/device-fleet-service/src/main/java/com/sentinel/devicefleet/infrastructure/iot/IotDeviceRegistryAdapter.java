package com.sentinel.devicefleet.infrastructure.iot;

import com.sentinel.devicefleet.application.port.out.IotDeviceRegistryPort;
import com.sentinel.devicefleet.application.port.out.IotProvisioningResult;
import com.sentinel.devicefleet.infrastructure.config.IotProperties;

import org.springframework.stereotype.Component;

import software.amazon.awssdk.services.iot.IotClient;
import software.amazon.awssdk.services.iot.model.AttachPolicyRequest;
import software.amazon.awssdk.services.iot.model.AttachThingPrincipalRequest;
import software.amazon.awssdk.services.iot.model.CreateKeysAndCertificateRequest;
import software.amazon.awssdk.services.iot.model.CreateKeysAndCertificateResponse;
import software.amazon.awssdk.services.iot.model.CreatePolicyRequest;
import software.amazon.awssdk.services.iot.model.CreateThingRequest;
import software.amazon.awssdk.services.iot.model.CreateThingResponse;
import software.amazon.awssdk.services.iot.model.DescribeEndpointRequest;
import software.amazon.awssdk.services.iot.model.ResourceAlreadyExistsException;

/**
 * RF01: registra o gateway como um Thing na AWS IoT Device Management com um
 * certificado X.509 novo, anexado a uma IoT Policy que restringe o gateway (via a
 * variável de política {@code ${iot:Connection.Thing.ThingName}}) a publicar/assinar
 * apenas nos tópicos do seu próprio Thing — princípio de menor privilégio recomendado
 * pela AWS para frotas de dispositivos IoT, em vez de uma policy compartilhada
 * irrestrita entre todos os gateways.
 */
@Component
public class IotDeviceRegistryAdapter implements IotDeviceRegistryPort {

    private static final String DATA_ATS_ENDPOINT_TYPE = "iot:Data-ATS";

    private static final String GATEWAY_POLICY_DOCUMENT = """
            {
              "Version": "2012-10-17",
              "Statement": [
                {
                  "Effect": "Allow",
                  "Action": "iot:Connect",
                  "Resource": "arn:aws:iot:*:*:client/${iot:Connection.Thing.ThingName}"
                },
                {
                  "Effect": "Allow",
                  "Action": ["iot:Publish", "iot:Receive"],
                  "Resource": "arn:aws:iot:*:*:topic/sites/*/gateways/${iot:Connection.Thing.ThingName}/*"
                },
                {
                  "Effect": "Allow",
                  "Action": "iot:Subscribe",
                  "Resource": "arn:aws:iot:*:*:topicfilter/sites/*/gateways/${iot:Connection.Thing.ThingName}/*"
                }
              ]
            }
            """;

    private final IotClient iotClient;
    private final IotProperties properties;
    private volatile String cachedDataAtsEndpoint;

    public IotDeviceRegistryAdapter(IotClient iotClient, IotProperties properties) {
        this.iotClient = iotClient;
        this.properties = properties;
    }

    @Override
    public IotProvisioningResult provision(String thingName) {
        CreateThingResponse thing = iotClient.createThing(CreateThingRequest.builder().thingName(thingName).build());

        CreateKeysAndCertificateResponse certificate = iotClient.createKeysAndCertificate(
                CreateKeysAndCertificateRequest.builder().setAsActive(true).build());

        iotClient.attachThingPrincipal(AttachThingPrincipalRequest.builder()
                .thingName(thingName)
                .principal(certificate.certificateArn())
                .build());

        ensurePolicyExists();
        iotClient.attachPolicy(AttachPolicyRequest.builder()
                .policyName(properties.policyName())
                .target(certificate.certificateArn())
                .build());

        return new IotProvisioningResult(
                thing.thingName(), thing.thingArn(), certificate.certificateArn(), certificate.certificatePem(),
                certificate.keyPair().privateKey(), dataAtsEndpoint());
    }

    /** RF01 é chamado por gateway individualmente — a policy compartilhada só precisa existir uma vez. */
    private void ensurePolicyExists() {
        try {
            iotClient.createPolicy(CreatePolicyRequest.builder()
                    .policyName(properties.policyName())
                    .policyDocument(GATEWAY_POLICY_DOCUMENT)
                    .build());
        } catch (ResourceAlreadyExistsException e) {
            // idempotente: a policy já foi criada em um provisionamento anterior
        }
    }

    private String dataAtsEndpoint() {
        if (cachedDataAtsEndpoint == null) {
            cachedDataAtsEndpoint = iotClient.describeEndpoint(
                    DescribeEndpointRequest.builder().endpointType(DATA_ATS_ENDPOINT_TYPE).build()).endpointAddress();
        }
        return cachedDataAtsEndpoint;
    }
}
