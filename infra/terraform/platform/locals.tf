# Metadados estruturais dos 9 serviços Java — fonte única usada por ECR,
# IAM, ALB (roteamento por path) e ECS (task definitions/services). As
# variáveis de ambiente específicas de cada serviço (que referenciam
# recursos como filas SQS e o RDS) ficam em service_environments.tf, não
# aqui, porque dependem de recursos declarados em outros arquivos.
#
# "paths" replica exatamente as anotações @RequestMapping de cada
# Controller (conferido nos 9 serviços antes de escrever isto) — o ALB
# roteia por prefixo de path, sem reescrever a URL, então precisa bater
# exatamente com o que cada serviço já expõe.

locals {
  service_names = [
    "auth-service",
    "camera-management-service",
    "event-ingestion-service",
    "media-service",
    "correlation-enrichment-service",
    "alerting-service",
    "device-fleet-service",
    "analytics-api-service",
    "audit-compliance-service",
  ]

  service_meta = {
    "auth-service" = {
      db_schema = "auth"
      paths     = ["/api/v1/auth*", "/api/v1/users*"]
      needs_efs = true
    }
    "camera-management-service" = {
      db_schema = "camera_mgmt"
      paths     = ["/api/v1/sites*", "/api/v1/cameras*", "/api/v1/gateways*"]
      needs_efs = false
    }
    "event-ingestion-service" = {
      db_schema = "event_ingestion"
      paths     = ["/api/v1/events*"]
      needs_efs = false
    }
    "media-service" = {
      db_schema = "media"
      paths     = ["/api/v1/media*"]
      needs_efs = false
    }
    "correlation-enrichment-service" = {
      db_schema = "correlation"
      paths     = ["/api/v1/rules*", "/api/v1/incidents*"]
      needs_efs = false
    }
    "alerting-service" = {
      db_schema = "alerting"
      paths     = ["/api/v1/notification-rules*", "/api/v1/alerts*"]
      needs_efs = false
    }
    "device-fleet-service" = {
      db_schema = "device_fleet"
      paths     = ["/api/v1/fleet*"]
      needs_efs = false
    }
    "analytics-api-service" = {
      db_schema = null # não usa Postgres (ver specs/progress.md, decisão da sessão)
      paths     = ["/api/v1/analytics*"]
      needs_efs = false
    }
    "audit-compliance-service" = {
      db_schema = "audit"
      paths     = ["/api/v1/audit*"]
      needs_efs = false
    }
  }

  db_services = [for name, meta in local.service_meta : name if meta.db_schema != null]

  container_port     = 8080
  health_check_path  = "/actuator/health"
  service_connect_ns = "sentinel.local"
}
