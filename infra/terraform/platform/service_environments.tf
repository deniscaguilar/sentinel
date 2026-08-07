# Variaveis de ambiente por servico - mesma logica ja usada em
# docker-compose.yml (relaxed binding do Spring: SENTINEL_X_Y_Z vira
# sentinel.x.y.z), mas apontando pra recursos AWS reais em vez do
# LocalStack. Diferenca importante: access-key-id/secret-access-key ficam
# em branco (default do application.yml de cada servico) - em producao os
# clients AWS SDK usam a IAM role da task (ver iam.tf) via
# DefaultCredentialsProvider, nao credenciais estaticas.

locals {
  # Service Connect resolve nomes curtos dentro do namespace (confirmado na
  # documentacao da AWS: "tasks that run in a namespace can use short names
  # to connect to services in the namespace", client_alias.dns_name nao
  # precisa ser fully-qualified) - mesma URL usada em docker-compose.yml
  # localmente, sem sufixo de namespace.
  service_connect_url = { for name in local.service_names : name => "http://${name}:${local.container_port}" }

  jwt_env = {
    SENTINEL_SECURITY_JWT_PUBLIC_KEY_URL = "${local.service_connect_url["auth-service"]}/api/v1/auth/public-key"
  }

  db_env_by_service = { for name in local.db_services : name => {
    SPRING_DATASOURCE_URL = "jdbc:postgresql://${aws_db_instance.main.endpoint}/${var.db_name}"
  } }

  db_secrets = [
    { name = "SPRING_DATASOURCE_USERNAME", valueFrom = "${aws_db_instance.main.master_user_secret[0].secret_arn}:username::" },
    { name = "SPRING_DATASOURCE_PASSWORD", valueFrom = "${aws_db_instance.main.master_user_secret[0].secret_arn}:password::" },
  ]

  service_extra_env = {
    "auth-service" = {
      SENTINEL_AUTH_JWT_PRIVATE_KEY_PATH = "/app/keys/auth-private.pem"
      SENTINEL_AUTH_JWT_PUBLIC_KEY_PATH  = "/app/keys/auth-public.pem"
    }

    "camera-management-service" = local.jwt_env

    "event-ingestion-service" = merge(local.jwt_env, {
      SENTINEL_INTEGRATION_CAMERA_MANAGEMENT_BASE_URL = local.service_connect_url["camera-management-service"]
      SENTINEL_MESSAGING_SQS_REGION                   = var.aws_region
      SENTINEL_MESSAGING_SQS_INBOUND_QUEUE_URL        = aws_sqs_queue.queues["event-ingestion-inbound"].url
      SENTINEL_MESSAGING_SQS_INTERNAL_QUEUE_URL       = aws_sqs_queue.queues["correlation-enrichment-inbound"].url
      SENTINEL_MESSAGING_SQS_DEAD_LETTER_QUEUE_URL    = aws_sqs_queue.queues["event-ingestion-dead-letter"].url
    })

    "media-service" = merge(local.jwt_env, {
      SENTINEL_STORAGE_S3_BUCKET = var.media_bucket_name
      SENTINEL_STORAGE_S3_REGION = var.aws_region
    })

    "correlation-enrichment-service" = merge(local.jwt_env, {
      SENTINEL_MESSAGING_SQS_REGION             = var.aws_region
      SENTINEL_MESSAGING_SQS_INBOUND_QUEUE_URL  = aws_sqs_queue.queues["correlation-enrichment-inbound"].url
      SENTINEL_MESSAGING_SQS_OUTBOUND_QUEUE_URL = aws_sqs_queue.queues["alerting-inbound"].url
    })

    "alerting-service" = merge(local.jwt_env, {
      SENTINEL_MESSAGING_SQS_REGION                = var.aws_region
      SENTINEL_MESSAGING_SQS_INBOUND_QUEUE_URL     = aws_sqs_queue.queues["alerting-inbound"].url
      SENTINEL_MESSAGING_SQS_DEAD_LETTER_QUEUE_URL = aws_sqs_queue.queues["alerting-dead-letter"].url
      SENTINEL_MESSAGING_SNS_REGION                = var.aws_region
    })

    "device-fleet-service" = merge(local.jwt_env, {
      SENTINEL_INTEGRATION_CAMERA_MANAGEMENT_BASE_URL      = local.service_connect_url["camera-management-service"]
      SENTINEL_MESSAGING_SQS_REGION                        = var.aws_region
      SENTINEL_MESSAGING_SQS_TELEMETRY_INBOUND_QUEUE_URL   = aws_sqs_queue.queues["device-fleet-telemetry-inbound"].url
      SENTINEL_MESSAGING_SQS_ROLLOUT_ACK_INBOUND_QUEUE_URL = aws_sqs_queue.queues["device-fleet-rollout-ack-inbound"].url
      SENTINEL_MESSAGING_SQS_ALERTING_OUTBOUND_QUEUE_URL   = aws_sqs_queue.queues["alerting-inbound"].url
      SENTINEL_AWS_IOT_REGION                              = var.aws_region
    })

    "analytics-api-service" = merge(local.jwt_env, {
      SENTINEL_INTEGRATION_CORRELATION_ENRICHMENT_BASE_URL = local.service_connect_url["correlation-enrichment-service"]
      SENTINEL_INTEGRATION_ALERTING_BASE_URL               = local.service_connect_url["alerting-service"]
      SENTINEL_INTEGRATION_MEDIA_BASE_URL                  = local.service_connect_url["media-service"]
      SENTINEL_ANALYTICS_ATHENA_REGION                     = var.aws_region
    })

    "audit-compliance-service" = merge(local.jwt_env, {
      SENTINEL_MESSAGING_SQS_REGION                         = var.aws_region
      SENTINEL_MESSAGING_SQS_INBOUND_QUEUE_URL              = aws_sqs_queue.queues["audit-inbound"].url
      SENTINEL_INTEGRATION_MEDIA_SERVICE_BASE_URL           = local.service_connect_url["media-service"]
      SENTINEL_INTEGRATION_EVENT_INGESTION_SERVICE_BASE_URL = local.service_connect_url["event-ingestion-service"]
      # sentinel.integration.{media-service,event-ingestion-service}.token
      # ficam de fora deliberadamente - RF03 do audit-compliance-service
      # depende de um JWT de sistema (bloqueio conhecido, specs/progress.md:
      # auth-service ainda nao tem fluxo de client-credentials). Precisa ser
      # configurado manualmente apos o primeiro apply.
    })
  }

  service_environment = { for name in local.service_names : name => merge(
    lookup(local.db_env_by_service, name, {}),
    lookup(local.service_extra_env, name, {}),
  ) }
}
