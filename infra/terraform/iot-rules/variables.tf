variable "aws_region" {
  description = "Região AWS onde o AWS IoT Core e as filas SQS já existem."
  type        = string
  default     = "us-east-1"
}

variable "events_queue_name" {
  description = <<-EOT
    Nome da fila SQS que event-ingestion-service consome (RF01 daquele
    spec) — precisa já existir; esta IaC não a cria, só concede permissão
    de sqs:SendMessage à regra do IoT Core. Nome fixado em
    specs/04-event-ingestion-service-spec.md / application.yml daquele
    serviço, não invente outro aqui.
  EOT
  type        = string
  default     = "event-ingestion-inbound"
}

variable "telemetry_queue_name" {
  description = <<-EOT
    Nome da fila SQS que device-fleet-service consome (RF02 daquele spec)
    — precisa já existir. Nome fixado em application.yml daquele serviço.
  EOT
  type        = string
  default     = "device-fleet-telemetry-inbound"
}

variable "rule_name_prefix" {
  description = <<-EOT
    Prefixo dos nomes das duas IoT Topic Rules e do role/policy IAM
    associados. Nomes de regra do IoT Core só aceitam [a-zA-Z0-9_] (sem
    hífen) — o prefixo é usado literalmente, sem sanitização.
  EOT
  type        = string
  default     = "sentinel"
}

variable "tags" {
  description = "Tags aplicadas a todos os recursos criados por este módulo."
  type        = map(string)
  default     = {}
}
