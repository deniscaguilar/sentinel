"""Ponte MQTT -> SQS para o teste E2E manual (ver e2e-test/README.md).

Em produção, quem faz esse papel é uma regra do AWS IoT Core (roteamento de
tópico MQTT para fila SQS) — infraestrutura (IaC), não código de nenhum
serviço deste projeto (ver specs/progress.md, Bloqueios conhecidos do
device-fleet-service). Este script existe só para fechar o loop localmente
neste teste manual, sem AWS real: assina os mesmos tópicos que o edge-agent
publica e encaminha o payload bruto (sem transformação) para a fila SQS
correspondente no LocalStack — igual a uma regra IoT Core "SELECT * " simples.

Tópicos -> filas:
  sites/+/events                      -> event-ingestion-inbound
  sites/+/gateways/+/telemetry        -> device-fleet-telemetry-inbound
"""

from __future__ import annotations

import logging
import os

import boto3
import paho.mqtt.client as mqtt

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
logger = logging.getLogger("mqtt-sqs-bridge")

MQTT_BROKER = os.environ["MQTT_BROKER"]
MQTT_PORT = int(os.environ.get("MQTT_PORT", "8883"))
MQTT_CA_PATH = os.environ["MQTT_CA_PATH"]
MQTT_CERT_PATH = os.environ["MQTT_CERT_PATH"]
MQTT_KEY_PATH = os.environ["MQTT_KEY_PATH"]

SQS_ENDPOINT = os.environ["SQS_ENDPOINT"]
SQS_REGION = os.environ.get("SQS_REGION", "us-east-1")
EVENTS_QUEUE_URL = os.environ["EVENTS_QUEUE_URL"]
TELEMETRY_QUEUE_URL = os.environ.get("TELEMETRY_QUEUE_URL")

sqs = boto3.client(
    "sqs",
    endpoint_url=SQS_ENDPOINT,
    region_name=SQS_REGION,
    aws_access_key_id="test",
    aws_secret_access_key="test",
)


def _forward(queue_url: str, payload: bytes, topic: str) -> None:
    try:
        sqs.send_message(QueueUrl=queue_url, MessageBody=payload.decode("utf-8"))
        logger.info("encaminhado topic=%s -> queue=%s (%d bytes)", topic, queue_url, len(payload))
    except Exception:
        logger.exception("falha ao encaminhar topic=%s para %s", topic, queue_url)


def on_connect(client: mqtt.Client, userdata: None, flags: dict, rc: int, properties: object = None) -> None:
    logger.info("conectado ao broker MQTT (rc=%s)", rc)
    client.subscribe("sites/+/events", qos=1)
    if TELEMETRY_QUEUE_URL:
        client.subscribe("sites/+/gateways/+/telemetry", qos=1)
    logger.info(
        "assinado sites/+/events"
        + (" e sites/+/gateways/+/telemetry" if TELEMETRY_QUEUE_URL else "")
    )


def on_message(client: mqtt.Client, userdata: None, message: mqtt.MQTTMessage) -> None:
    if message.topic.endswith("/events"):
        _forward(EVENTS_QUEUE_URL, message.payload, message.topic)
    elif message.topic.endswith("/telemetry"):
        if TELEMETRY_QUEUE_URL:
            _forward(TELEMETRY_QUEUE_URL, message.payload, message.topic)
    else:
        logger.warning("tópico inesperado ignorado: %s", message.topic)


def main() -> None:
    client = mqtt.Client(client_id="mqtt-sqs-bridge", protocol=mqtt.MQTTv5)
    client.tls_set(ca_certs=MQTT_CA_PATH, certfile=MQTT_CERT_PATH, keyfile=MQTT_KEY_PATH)
    client.on_connect = on_connect
    client.on_message = on_message
    client.connect(MQTT_BROKER, MQTT_PORT)
    logger.info("bridge iniciada, aguardando mensagens...")
    client.loop_forever()


if __name__ == "__main__":
    main()
