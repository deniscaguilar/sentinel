# Frontend (Next.js) — não é um dos 9 serviços Java, então fica fora dos
# `for_each = toset(local.service_names)` genéricos usados no resto deste
# módulo (ecr.tf, ecs_services.tf, alb.tf, iam.tf): a forma é diferente o
# bastante (health check path próprio, sem banco/EFS/fila, variáveis de
# ambiente são URLs de outros serviços em vez de config Spring, rota do ALB
# é um catch-all "/*" em vez de paths específicos) que forçar no mesmo loop
# exigiria condicionais espalhados por todo lugar — mais simples um arquivo
# à parte reaproveitando VPC/ALB/cluster/security groups já criados acima.
#
# Ver specs/11-dashboard-spec.md, seção "Deploy".

resource "aws_ecr_repository" "dashboard" {
  name                 = "sentinel/dashboard"
  image_tag_mutability = "MUTABLE"
  force_delete         = true # mesmo racional de ecr.tf — não travar o destroy com imagem publicada

  image_scanning_configuration {
    scan_on_push = true
  }

  tags = { Name = "dashboard" }
}

resource "aws_ecr_lifecycle_policy" "dashboard" {
  repository = aws_ecr_repository.dashboard.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "keep last 20 images"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 20
      }
      action = { type = "expire" }
    }]
  })
}

resource "aws_cloudwatch_log_group" "dashboard" {
  name              = "/ecs/sentinel-${var.environment}/dashboard"
  retention_in_days = var.log_retention_days
}

# Task role vazia de propósito: o dashboard nunca chama uma API da AWS
# diretamente (só HTTP para os outros 8 serviços via Service Connect, ver
# lib/api/config.ts) — sem policy inline, diferente das task roles dos
# serviços Java em iam.tf.
resource "aws_iam_role" "dashboard_task" {
  name               = "sentinel-${var.environment}-dashboard-task"
  assume_role_policy = data.aws_iam_policy_document.ecs_tasks_assume_role.json
}

resource "aws_ecs_task_definition" "dashboard" {
  family                   = "sentinel-${var.environment}-dashboard"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.ecs_task_cpu
  memory                   = var.ecs_task_memory
  execution_role_arn       = aws_iam_role.ecs_execution.arn
  task_role_arn            = aws_iam_role.dashboard_task.arn

  container_definitions = jsonencode([{
    name      = "dashboard"
    image     = "${aws_ecr_repository.dashboard.repository_url}:${var.image_tag}"
    essential = true

    portMappings = [{
      containerPort = local.container_port
      name          = "dashboard"
      appProtocol   = "http"
    }]

    # COOKIE_SECURE não é setado aqui de propósito — o default do código
    # (secure=true) é o exigido em produção (RNF02 de specs/11-dashboard-spec.md).
    # Só docker-compose.yml local, sem HTTPS, sobrescreve para "false".
    environment = [
      { name = "AUTH_SERVICE_URL", value = local.service_connect_url["auth-service"] },
      { name = "CAMERA_MANAGEMENT_SERVICE_URL", value = local.service_connect_url["camera-management-service"] },
      { name = "ANALYTICS_API_SERVICE_URL", value = local.service_connect_url["analytics-api-service"] },
      { name = "CORRELATION_ENRICHMENT_SERVICE_URL", value = local.service_connect_url["correlation-enrichment-service"] },
      { name = "ALERTING_SERVICE_URL", value = local.service_connect_url["alerting-service"] },
      { name = "DEVICE_FLEET_SERVICE_URL", value = local.service_connect_url["device-fleet-service"] },
      { name = "AUDIT_COMPLIANCE_SERVICE_URL", value = local.service_connect_url["audit-compliance-service"] },
    ]

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.dashboard.name
        "awslogs-region"        = var.aws_region
        "awslogs-stream-prefix" = "ecs"
      }
    }
  }])

  tags = { Name = "dashboard" }
}

resource "aws_lb_target_group" "dashboard" {
  name        = "sentinel-dashboard"
  port        = local.container_port
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = "/api/health" # não é Spring — sem /actuator/health (ver Dockerfile do dashboard)
    protocol            = "HTTP"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 15
    timeout             = 5
    matcher             = "200"
  }

  deregistration_delay = 30

  tags = { Name = "dashboard" }
}

# Prioridade sempre maior que qualquer rota específica dos 9 serviços
# (calculada, não fixa — nunca fica desatualizada se um path novo entrar em
# locals.tf). Precisa ser a ÚLTIMA regra avaliada pelo ALB: menor número =
# avaliado primeiro, e "/*" casaria com tudo se viesse antes das rotas
# /api/v1/* específicas.
resource "aws_lb_listener_rule" "dashboard" {
  listener_arn = aws_lb_listener.http.arn
  priority     = max([for r in local.path_rules : r.priority]...) + 1

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.dashboard.arn
  }

  condition {
    path_pattern {
      values = ["/*"]
    }
  }
}

resource "aws_ecs_service" "dashboard" {
  name            = "dashboard"
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.dashboard.arn
  desired_count   = var.ecs_desired_count
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = [for s in aws_subnet.private : s.id]
    security_groups  = [aws_security_group.ecs_tasks.id]
    assign_public_ip = false
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.dashboard.arn
    container_name   = "dashboard"
    container_port   = local.container_port
  }

  # Sem service_connect_configuration: nenhum outro serviço chama o
  # dashboard via DNS interno — só o ALB público fala com ele.

  tags = { Name = "dashboard" }
}
