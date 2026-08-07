locals {
  container_definitions = { for name in local.service_names : name => jsonencode([{
    name      = name
    image     = "${aws_ecr_repository.services[name].repository_url}:${var.image_tag}"
    essential = true

    portMappings = [{
      containerPort = local.container_port
      name          = name
      appProtocol   = "http"
    }]

    environment = [for k, v in local.service_environment[name] : { name = k, value = v }]
    secrets     = contains(local.db_services, name) ? local.db_secrets : []

    mountPoints = local.service_meta[name].needs_efs ? [{
      sourceVolume  = "auth-keys"
      containerPath = "/app/keys"
    }] : []

    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.services[name].name
        "awslogs-region"        = var.aws_region
        "awslogs-stream-prefix" = "ecs"
      }
    }
  }]) }
}

resource "aws_ecs_task_definition" "services" {
  for_each = toset(local.service_names)

  family                   = "sentinel-${var.environment}-${each.value}"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.ecs_task_cpu
  memory                   = var.ecs_task_memory
  execution_role_arn       = aws_iam_role.ecs_execution.arn
  task_role_arn            = aws_iam_role.task[each.value].arn
  container_definitions    = local.container_definitions[each.value]

  dynamic "volume" {
    for_each = local.service_meta[each.value].needs_efs ? [1] : []
    content {
      name = "auth-keys"
      efs_volume_configuration {
        file_system_id     = aws_efs_file_system.auth_keys.id
        transit_encryption = "ENABLED"
        authorization_config {
          access_point_id = aws_efs_access_point.auth_keys.id
          iam             = "ENABLED"
        }
      }
    }
  }

  tags = { Name = each.value }
}

resource "aws_ecs_service" "services" {
  for_each = toset(local.service_names)

  name            = each.value
  cluster         = aws_ecs_cluster.main.id
  task_definition = aws_ecs_task_definition.services[each.value].arn
  desired_count   = var.ecs_desired_count
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = [for s in aws_subnet.private : s.id]
    security_groups  = [aws_security_group.ecs_tasks.id]
    assign_public_ip = false
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.services[each.value].arn
    container_name   = each.value
    container_port   = local.container_port
  }

  service_connect_configuration {
    enabled   = true
    namespace = aws_service_discovery_http_namespace.sentinel.arn

    service {
      port_name      = each.value
      discovery_name = each.value

      client_alias {
        dns_name = each.value
        port     = local.container_port
      }
    }

    log_configuration {
      log_driver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.services[each.value].name
        "awslogs-region"        = var.aws_region
        "awslogs-stream-prefix" = "service-connect"
      }
    }
  }

  # A task role de auth-service precisa da permissao IAM concedida via EFS
  # access point (authorization_config.iam = "ENABLED" no volume) antes que
  # a task consiga montar o volume.
  depends_on = [aws_iam_role_policy.task]

  tags = { Name = each.value }
}
