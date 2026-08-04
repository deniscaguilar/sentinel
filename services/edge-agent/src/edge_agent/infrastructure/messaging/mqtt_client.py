"""Conexão MQTT/TLS compartilhada com o AWS IoT Core — usada tanto para
publicar eventos (RF05, MqttEventPublisher) quanto telemetria de saúde
(RF08, MqttHealthReporter), evitando abrir duas conexões TLS no mesmo
gateway.
"""
from __future__ import annotations

import paho.mqtt.client as mqtt


def connect(
    broker: str,
    port: int,
    cert_path: str,
    key_path: str,
    ca_path: str,
    client_id: str,
) -> mqtt.Client:
    client = mqtt.Client(client_id=client_id, protocol=mqtt.MQTTv5)
    client.tls_set(ca_certs=ca_path, certfile=cert_path, keyfile=key_path)
    client.connect(broker, port)
    client.loop_start()
    return client
