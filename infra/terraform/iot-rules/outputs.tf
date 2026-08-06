output "events_rule_arn" {
  description = "ARN da regra que roteia sites/+/events para a fila do event-ingestion-service."
  value       = aws_iot_topic_rule.events_to_sqs.arn
}

output "telemetry_rule_arn" {
  description = "ARN da regra que roteia sites/+/gateways/+/telemetry para a fila do device-fleet-service."
  value       = aws_iot_topic_rule.telemetry_to_sqs.arn
}

output "iot_to_sqs_role_arn" {
  description = "ARN da IAM role assumida pelo IoT Core para publicar nas filas SQS."
  value       = aws_iam_role.iot_to_sqs.arn
}
