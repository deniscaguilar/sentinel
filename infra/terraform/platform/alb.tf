# ALB publico, roteamento por path (sem dominio proprio ainda -> sem
# host-based routing nem HTTPS/ACM; ver README.md deste modulo). Os paths
# usados replicam exatamente os @RequestMapping de cada servico (locals.tf)
# - o ALB encaminha o path original sem reescrever, entao precisam bater.

resource "aws_lb" "public" {
  name               = "sentinel-${var.environment}"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [aws_security_group.alb.id]
  subnets            = [for s in aws_subnet.public : s.id]

  tags = { Name = "sentinel-${var.environment}" }
}

resource "aws_lb_target_group" "services" {
  for_each = toset(local.service_names)

  name        = "sentinel-${substr(each.value, 0, 23)}" # AWS limita nome de target group a 32 chars
  port        = local.container_port
  protocol    = "HTTP"
  vpc_id      = aws_vpc.main.id
  target_type = "ip"

  health_check {
    path                = local.health_check_path
    protocol            = "HTTP"
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 15
    timeout             = 5
    matcher             = "200"
  }

  # Fargate substitui a task inteira a cada deploy - sem isso, o ALB
  # derruba a conexao em voo assim que a task antiga some do target group.
  deregistration_delay = 30

  tags = { Name = each.value }
}

resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.public.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"
    fixed_response {
      status_code  = "404"
      content_type = "text/plain"
      message_body = "not found"
    }
  }
}

locals {
  path_rules_list = flatten([
    for name, meta in local.service_meta : [
      for path in meta.paths : { service = name, path = path }
    ]
  ])
  path_rules = { for idx, item in local.path_rules_list : "${item.service}-${idx}" => merge(item, { priority = idx + 1 }) }
}

resource "aws_lb_listener_rule" "services" {
  for_each = local.path_rules

  listener_arn = aws_lb_listener.http.arn
  priority     = each.value.priority

  action {
    type             = "forward"
    target_group_arn = aws_lb_target_group.services[each.value.service].arn
  }

  condition {
    path_pattern {
      values = [each.value.path]
    }
  }
}
