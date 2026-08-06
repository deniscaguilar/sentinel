# Substitui, para o ambiente real de piloto, a "ponte" manual usada só para
# teste local (e2e-test/mqtt_sqs_bridge.py, ver TESTE-E2E.md) — em produção
# quem roteia mensagem MQTT publicada pelo edge-agent para as filas SQS
# consumidas pelos serviços Java é o AWS IoT Core Rules Engine, não código
# de aplicação. Ver specs/progress.md, bloqueios conhecidos do
# device-fleet-service.
#
# Assume que as filas SQS já existem (criadas fora deste módulo, mesma
# convenção do restante do projeto nesta fase de piloto — ver
# .github/workflows/deploy.yml) — só concede a permissão de
# sqs:SendMessage e cria as duas regras de roteamento.

data "aws_sqs_queue" "events" {
  name = var.events_queue_name
}

data "aws_sqs_queue" "telemetry" {
  name = var.telemetry_queue_name
}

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
  name               = "${var.rule_name_prefix}_iot_topic_rule_to_sqs"
  assume_role_policy = data.aws_iam_policy_document.iot_assume_role.json
  tags               = var.tags
}

data "aws_iam_policy_document" "iot_sqs_send" {
  statement {
    actions = ["sqs:SendMessage"]
    resources = [
      data.aws_sqs_queue.events.arn,
      data.aws_sqs_queue.telemetry.arn,
    ]
  }
}

resource "aws_iam_role_policy" "iot_to_sqs" {
  name   = "${var.rule_name_prefix}_iot_topic_rule_to_sqs"
  role   = aws_iam_role.iot_to_sqs.id
  policy = data.aws_iam_policy_document.iot_sqs_send.json
}

# Roteia sites/{site_id}/events (MqttEventPublisher, edge-agent) para a fila
# que event-ingestion-service consome (RF01, specs/04-event-ingestion-service-spec.md).
resource "aws_iot_topic_rule" "events_to_sqs" {
  name        = "${var.rule_name_prefix}_events_to_sqs"
  description = "Roteia eventos do edge-agent (sites/+/events) para event-ingestion-inbound (RF01 do event-ingestion-service)."
  enabled     = true
  sql         = "SELECT * FROM 'sites/+/events'"
  sql_version = "2016-03-23"

  sqs {
    queue_url  = data.aws_sqs_queue.events.url
    role_arn   = aws_iam_role.iot_to_sqs.arn
    use_base64 = false
  }

  tags = var.tags
}

# Roteia sites/{site_id}/gateways/{gateway_id}/telemetry (MqttHealthReporter,
# edge-agent) para a fila que device-fleet-service consome (RF02,
# specs/03-device-fleet-service-spec.md — contrato confirmado em
# TelemetryEnvelopeParser.java e revalidado em TESTE-E2E.md).
resource "aws_iot_topic_rule" "telemetry_to_sqs" {
  name        = "${var.rule_name_prefix}_telemetry_to_sqs"
  description = "Roteia telemetria do edge-agent (sites/+/gateways/+/telemetry) para device-fleet-telemetry-inbound (RF02 do device-fleet-service)."
  enabled     = true
  sql         = "SELECT * FROM 'sites/+/gateways/+/telemetry'"
  sql_version = "2016-03-23"

  sqs {
    queue_url  = data.aws_sqs_queue.telemetry.url
    role_arn   = aws_iam_role.iot_to_sqs.arn
    use_base64 = false
  }

  tags = var.tags
}
