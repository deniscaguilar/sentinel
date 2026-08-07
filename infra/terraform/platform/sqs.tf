# As 8 filas usadas pelos serviços Java (nomes fixados nos respectivos
# application.yml — não são arbitrários). As duas filas "*-dead-letter" são
# escritas diretamente pela aplicação após esgotar as tentativas de envio
# (ver specs/progress.md, alerting-service/event-ingestion-service) — não
# uma redrive policy nativa do SQS baseada em contagem de recebimentos, que
# seria um mecanismo diferente do que o código implementa.

resource "aws_sqs_queue" "queues" {
  for_each = toset([
    "event-ingestion-inbound",
    "event-ingestion-dead-letter",
    "correlation-enrichment-inbound",
    "alerting-inbound",
    "alerting-dead-letter",
    "audit-inbound",
    "device-fleet-telemetry-inbound",
    "device-fleet-rollout-ack-inbound",
  ])

  name                      = each.value
  sqs_managed_sse_enabled   = true
  receive_wait_time_seconds = 20 # long-polling — bate com poll-wait-time-seconds das aplicações

  tags = { Name = each.value }
}
