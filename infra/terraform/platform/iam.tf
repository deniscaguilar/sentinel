data "aws_iam_policy_document" "ecs_tasks_assume_role" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

# Role de execucao: usada pelo AGENTE do ECS (pull de imagem no ECR, grava
# logs, busca secrets referenciados na task definition) - compartilhada
# pelos 9 servicos, ja que nao e a fronteira de permissao da aplicacao em
# si (essa e a task role, abaixo, escopada por servico).
resource "aws_iam_role" "ecs_execution" {
  name               = "sentinel-${var.environment}-ecs-execution"
  assume_role_policy = data.aws_iam_policy_document.ecs_tasks_assume_role.json
}

resource "aws_iam_role_policy_attachment" "ecs_execution_managed" {
  role       = aws_iam_role.ecs_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

data "aws_iam_policy_document" "ecs_execution_secrets" {
  statement {
    actions   = ["secretsmanager:GetSecretValue"]
    resources = [aws_db_instance.main.master_user_secret[0].secret_arn]
  }
}

resource "aws_iam_role_policy" "ecs_execution_secrets" {
  name   = "read-rds-secret"
  role   = aws_iam_role.ecs_execution.id
  policy = data.aws_iam_policy_document.ecs_execution_secrets.json
}

# --- Task roles (uma por servico, permissao minima conforme o que cada um
# realmente chama na AWS - ver src/main/java de cada servico) ---

resource "aws_iam_role" "task" {
  for_each = toset(local.service_names)

  name               = "sentinel-${var.environment}-${each.value}-task"
  assume_role_policy = data.aws_iam_policy_document.ecs_tasks_assume_role.json
}

locals {
  sns_email_topic_arn_pattern = "arn:aws:sns:${var.aws_region}:${data.aws_caller_identity.current.account_id}:sentinel-alert-email-*"
}

data "aws_iam_policy_document" "task_event_ingestion" {
  statement {
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.queues["event-ingestion-inbound"].arn]
  }
  statement {
    actions = ["sqs:SendMessage"]
    resources = [
      aws_sqs_queue.queues["correlation-enrichment-inbound"].arn,
      aws_sqs_queue.queues["event-ingestion-dead-letter"].arn,
    ]
  }
}

data "aws_iam_policy_document" "task_media" {
  statement {
    actions   = ["s3:GetObject", "s3:PutObject", "s3:DeleteObject", "s3:CopyObject"]
    resources = ["${aws_s3_bucket.media.arn}/*"]
  }
  statement {
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.media.arn]
  }
}

data "aws_iam_policy_document" "task_correlation_enrichment" {
  statement {
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.queues["correlation-enrichment-inbound"].arn]
  }
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.queues["alerting-inbound"].arn]
  }
}

data "aws_iam_policy_document" "task_alerting" {
  statement {
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.queues["alerting-inbound"].arn]
  }
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.queues["alerting-dead-letter"].arn]
  }
  statement {
    # Um topico SNS por destinatario, criado em runtime pelo proprio
    # servico (CreateTopic/Subscribe idempotentes, ver
    # SnsEmailNotificationSender em specs/progress.md) - sem uma lista
    # fixa de ARNs para conceder de antemao, escopado por prefixo de nome.
    actions = [
      "sns:CreateTopic",
      "sns:Subscribe",
      "sns:Publish",
      "sns:GetTopicAttributes",
      "sns:ListSubscriptionsByTopic",
    ]
    resources = [local.sns_email_topic_arn_pattern]
  }
}

data "aws_iam_policy_document" "task_device_fleet" {
  statement {
    actions = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [
      aws_sqs_queue.queues["device-fleet-telemetry-inbound"].arn,
      aws_sqs_queue.queues["device-fleet-rollout-ack-inbound"].arn,
    ]
  }
  statement {
    actions   = ["sqs:SendMessage"]
    resources = [aws_sqs_queue.queues["alerting-inbound"].arn]
  }
  statement {
    # RF01: registro de Thing + certificado (IotDeviceRegistryAdapter).
    # CreateKeysAndCertificate/CreatePolicy/DescribeEndpoint nao suportam
    # restricao por recurso na API do IoT - "*" e o unico valor valido.
    actions = [
      "iot:CreateThing",
      "iot:CreateKeysAndCertificate",
      "iot:CreatePolicy",
      "iot:DescribeEndpoint",
    ]
    resources = ["*"]
  }
  statement {
    actions   = ["iot:AttachThingPrincipal"]
    resources = ["arn:aws:iot:${var.aws_region}:${data.aws_caller_identity.current.account_id}:thing/*"]
  }
  statement {
    actions   = ["iot:AttachPolicy"]
    resources = ["arn:aws:iot:${var.aws_region}:${data.aws_caller_identity.current.account_id}:policy/sentinel-gateway-policy"]
  }
  statement {
    # RF04: publicacao de comando via IoT Data Plane.
    actions   = ["iotdataplane:Publish"]
    resources = ["arn:aws:iotdataplane:${var.aws_region}:${data.aws_caller_identity.current.account_id}:topic/sites/*"]
  }
}

data "aws_iam_policy_document" "task_analytics_api" {
  statement {
    actions = [
      "athena:StartQueryExecution",
      "athena:GetQueryExecution",
      "athena:GetQueryResults",
      "athena:GetWorkGroup",
    ]
    resources = ["arn:aws:athena:${var.aws_region}:${data.aws_caller_identity.current.account_id}:workgroup/primary"]
  }
  statement {
    actions = ["glue:GetDatabase", "glue:GetTable", "glue:GetPartitions"]
    resources = [
      "arn:aws:glue:${var.aws_region}:${data.aws_caller_identity.current.account_id}:catalog",
      "arn:aws:glue:${var.aws_region}:${data.aws_caller_identity.current.account_id}:database/${aws_glue_catalog_database.events.name}",
      "arn:aws:glue:${var.aws_region}:${data.aws_caller_identity.current.account_id}:table/${aws_glue_catalog_database.events.name}/${aws_glue_catalog_table.raw_events.name}",
    ]
  }
  statement {
    actions   = ["s3:GetObject", "s3:PutObject"]
    resources = ["${aws_s3_bucket.athena_results.arn}/*"]
  }
  statement {
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.athena_results.arn]
  }
  statement {
    actions   = ["s3:GetObject"]
    resources = ["${aws_s3_bucket.events_raw.arn}/*"]
  }
  statement {
    actions   = ["s3:ListBucket"]
    resources = [aws_s3_bucket.events_raw.arn]
  }
}

data "aws_iam_policy_document" "task_audit_compliance" {
  statement {
    actions   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
    resources = [aws_sqs_queue.queues["audit-inbound"].arn]
  }
}

# EFS exige autorizacao IAM explicita da task role quando o volume usa
# authorization_config.iam = "ENABLED" (ver ecs_services.tf) - sem isso a
# montagem do volume falha mesmo com o security group liberado.
data "aws_iam_policy_document" "task_auth_service" {
  statement {
    actions   = ["elasticfilesystem:ClientMount", "elasticfilesystem:ClientWrite"]
    resources = [aws_efs_file_system.auth_keys.arn]
    condition {
      test     = "StringEquals"
      variable = "elasticfilesystem:AccessPointArn"
      values   = [aws_efs_access_point.auth_keys.arn]
    }
  }
}

# camera-management-service nao chama nenhuma API da AWS em runtime (so
# fala com o proprio Postgres e HTTP) - sem policy inline para ele.
locals {
  task_policy_json_by_service = {
    "auth-service"                   = data.aws_iam_policy_document.task_auth_service.json
    "event-ingestion-service"        = data.aws_iam_policy_document.task_event_ingestion.json
    "media-service"                  = data.aws_iam_policy_document.task_media.json
    "correlation-enrichment-service" = data.aws_iam_policy_document.task_correlation_enrichment.json
    "alerting-service"               = data.aws_iam_policy_document.task_alerting.json
    "device-fleet-service"           = data.aws_iam_policy_document.task_device_fleet.json
    "analytics-api-service"          = data.aws_iam_policy_document.task_analytics_api.json
    "audit-compliance-service"       = data.aws_iam_policy_document.task_audit_compliance.json
  }
}

resource "aws_iam_role_policy" "task" {
  for_each = local.task_policy_json_by_service

  name   = "${each.key}-permissions"
  role   = aws_iam_role.task[each.key].id
  policy = each.value
}
