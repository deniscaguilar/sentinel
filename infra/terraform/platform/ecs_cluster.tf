resource "aws_ecs_cluster" "main" {
  name = "sentinel-${var.environment}"

  setting {
    name  = "containerInsights"
    value = "enabled"
  }

  tags = { Name = "sentinel-${var.environment}" }
}

# Cloud Map namespace para Service Connect - trafego servico-a-servico
# (ex.: event-ingestion-service chamando camera-management-service) resolve
# via DNS interno "<nome-do-servico>.sentinel.local:8080", sem passar pelo
# ALB publico. Substitui os hostnames simples do Docker Compose local
# (ex.: "http://camera-management-service:8080") - ver
# service_environments.tf para os *_BASE_URL usando este namespace.
resource "aws_service_discovery_http_namespace" "sentinel" {
  name = local.service_connect_ns
}

resource "aws_cloudwatch_log_group" "services" {
  for_each = toset(local.service_names)

  name              = "/ecs/sentinel-${var.environment}/${each.value}"
  retention_in_days = var.log_retention_days
}
