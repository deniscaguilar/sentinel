# Regras do AWS IoT Core Rules Engine - substituem em producao a ponte
# manual usada so para o teste E2E local (e2e-test/mqtt_sqs_bridge.py, ver
# TESTE-E2E.md). Consolidado neste modulo (nao um state/modulo Terraform
# separado) porque referencia diretamente as filas SQS criadas aqui
# (sqs.tf) - manter em dois state files exigiria coordenar ordem de apply
# e duplicaria a definicao de quais filas existem.
#
# O provisionamento do certificado/Thing por gateway (RF01 do
# device-fleet-service) e feito pela aplicacao em runtime via API do
# device-fleet-service - nao faz parte desta IaC.

data "aws_iam_policy_document" "iot_assume_role" {
  statement {
    actions = ["sts:AssumeRole"]

    principals {
      type        = "Service"
      identifiers = ["iot.amazonaws.com"]
    }
  }
}

resource "aws_iam_role" "iot_to_sqs" {
  name               = "sentinel-${var.environment}-iot-to-sqs"
  assume_role_policy = data.aws_iam_policy_document.iot_assume_role.json
}

data "aws_iam_policy_document" "iot_sqs_send" {
  statement {
    actions = ["sqs:SendMessage"]
    resources = [
      aws_sqs_queue.queues["event-ingestion-inbound"].arn,
      aws_sqs_queue.queues["device-fleet-telemetry-inbound"].arn,
    ]
  }
}

resource "aws_iam_role_policy" "iot_to_sqs" {
  name   = "sentinel-${var.environment}-iot-to-sqs"
  role   = aws_iam_role.iot_to_sqs.id
  policy = data.aws_iam_policy_document.iot_sqs_send.json
}

# Roteia sites/{site_id}/events (MqttEventPublisher, edge-agent) para a fila
# que event-ingestion-service consome (RF01, specs/04-event-ingestion-service-spec.md).
resource "aws_iot_topic_rule" "events_to_sqs" {
  name        = "sentinel_${var.environment}_events_to_sqs"
  description = "Routes edge-agent events (sites/+/events) to event-ingestion-inbound."
  enabled     = true
  sql         = "SELECT * FROM 'sites/+/events'"
  sql_version = "2016-03-23"

  sqs {
    queue_url  = aws_sqs_queue.queues["event-ingestion-inbound"].url
    role_arn   = aws_iam_role.iot_to_sqs.arn
    use_base64 = false
  }

  tags = { Name = "events-to-sqs" }
}

# Roteia sites/{site_id}/gateways/{gateway_id}/telemetry (MqttHealthReporter,
# edge-agent) para a fila que device-fleet-service consome (RF02,
# specs/03-device-fleet-service-spec.md - contrato confirmado em
# TelemetryEnvelopeParser.java e revalidado em TESTE-E2E.md).
resource "aws_iot_topic_rule" "telemetry_to_sqs" {
  name        = "sentinel_${var.environment}_telemetry_to_sqs"
  description = "Routes edge-agent telemetry (sites/+/gateways/+/telemetry) to device-fleet-telemetry-inbound."
  enabled     = true
  sql         = "SELECT * FROM 'sites/+/gateways/+/telemetry'"
  sql_version = "2016-03-23"

  sqs {
    queue_url  = aws_sqs_queue.queues["device-fleet-telemetry-inbound"].url
    role_arn   = aws_iam_role.iot_to_sqs.arn
    use_base64 = false
  }

  tags = { Name = "telemetry-to-sqs" }
}
