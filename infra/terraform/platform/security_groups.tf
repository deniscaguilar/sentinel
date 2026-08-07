# Descrições dos security groups/regras usam só ASCII — a API da AWS
# restringe esse campo a um conjunto de caracteres que não inclui acentos
# (erro descoberto ao rodar terraform validate: "doesn't comply with
# restrictions" em ingress.description).

resource "aws_security_group" "alb" {
  name_prefix = "sentinel-${var.environment}-alb-"
  description = "Public ALB - inbound HTTP from internet, outbound to ECS tasks only."
  vpc_id      = aws_vpc.main.id

  ingress {
    description = "Public HTTP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  egress {
    description = "To ECS tasks"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  lifecycle {
    create_before_destroy = true
  }

  tags = { Name = "sentinel-${var.environment}-alb" }
}

resource "aws_security_group" "ecs_tasks" {
  name_prefix = "sentinel-${var.environment}-ecs-tasks-"
  description = "Fargate tasks for the 9 services - inbound from ALB and from each other (Service Connect)."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "ALB to services"
    from_port       = 8080
    to_port         = 8080
    protocol        = "tcp"
    security_groups = [aws_security_group.alb.id]
  }

  egress {
    description = "Outbound to ECR/CloudWatch/RDS/SQS/SNS/S3/IoT/Athena via NAT"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  lifecycle {
    create_before_destroy = true
  }

  tags = { Name = "sentinel-${var.environment}-ecs-tasks" }
}

# Regra à parte (em vez de dentro do bloco acima) para evitar referência
# cíclica do security group a si mesmo na mesma definição de recurso —
# tráfego entre tasks (Service Connect: chamadas HTTP serviço-a-serviço).
resource "aws_vpc_security_group_ingress_rule" "ecs_tasks_self" {
  security_group_id            = aws_security_group.ecs_tasks.id
  description                  = "Between tasks (Service Connect)"
  referenced_security_group_id = aws_security_group.ecs_tasks.id
  ip_protocol                  = "tcp"
  from_port                    = 0
  to_port                      = 65535
}

resource "aws_security_group" "rds" {
  name_prefix = "sentinel-${var.environment}-rds-"
  description = "PostgreSQL - reachable only from ECS tasks."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "ECS tasks to Postgres"
    from_port       = 5432
    to_port         = 5432
    protocol        = "tcp"
    security_groups = [aws_security_group.ecs_tasks.id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  lifecycle {
    create_before_destroy = true
  }

  tags = { Name = "sentinel-${var.environment}-rds" }
}

# EFS guarda as chaves RSA do auth-service (RNF02) — único serviço que monta
# este volume.
resource "aws_security_group" "efs" {
  name_prefix = "sentinel-${var.environment}-efs-"
  description = "EFS (auth-service RSA keys) - reachable only from ECS tasks."
  vpc_id      = aws_vpc.main.id

  ingress {
    description     = "ECS tasks to EFS (NFS)"
    from_port       = 2049
    to_port         = 2049
    protocol        = "tcp"
    security_groups = [aws_security_group.ecs_tasks.id]
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  lifecycle {
    create_before_destroy = true
  }

  tags = { Name = "sentinel-${var.environment}-efs" }
}
