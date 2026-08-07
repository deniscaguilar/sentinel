# Uma única instância RDS Postgres, um schema por serviço (specs/00-overview.md,
# "Convenções de dados": "schema por serviço... no mesmo cluster no piloto").
# Cada serviço aplica sua própria migration Flyway no schema correspondente
# na inicialização — nada a fazer aqui além de criar o banco vazio.
#
# Usuário compartilhado entre todos os 8 serviços que usam banco (em vez de
# um usuário por serviço): criar usuários/roles adicionais no Postgres exige
# rodar SQL contra a instância (não é uma chamada de API da AWS, então não
# tem um recurso nativo do provider aws — precisaria do provider community
# "cyrilgdn/postgresql", que exige conectividade de rede direta da máquina
# rodando `terraform apply` até o RDS, hoje privado). Mesma simplificação já
# usada em desenvolvimento local (docker-compose): isolamento é por schema
# (cada serviço só aplica DDL/DML no seu próprio schema via Flyway/JPA),
# não por permissão de banco. Revisitar com o provider postgresql (rodando
# o apply de dentro da VPC, ex.: via Session Manager/CodeBuild) se precisar
# de isolamento real por credencial.

resource "aws_db_subnet_group" "main" {
  name       = "sentinel-${var.environment}"
  subnet_ids = [for s in aws_subnet.private : s.id]
  tags       = { Name = "sentinel-${var.environment}" }
}

data "aws_rds_engine_version" "postgres" {
  engine  = "postgres"
  version = "16"
  latest  = true
}

resource "aws_db_instance" "main" {
  identifier     = "sentinel-${var.environment}"
  engine         = "postgres"
  engine_version = data.aws_rds_engine_version.postgres.version_actual

  instance_class        = var.rds_instance_class
  allocated_storage     = var.rds_allocated_storage_gb
  storage_type          = "gp3"
  storage_encrypted     = true
  max_allocated_storage = var.rds_allocated_storage_gb * 5 # autoscaling de storage, teto = 5x o inicial

  db_name  = var.db_name
  username = var.db_master_username
  # Sem "password": AWS gerencia a senha e a guarda no Secrets Manager (ver
  # master_user_secret abaixo) — nenhum segredo em texto puro no state nem
  # neste arquivo.
  manage_master_user_password = true

  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.rds.id]

  multi_az = false # RNF do piloto: HA Multi-AZ fica para a fase de expansão

  backup_retention_period   = 7
  skip_final_snapshot       = false
  final_snapshot_identifier = "sentinel-${var.environment}-final"
  deletion_protection       = true
  apply_immediately         = false # mudanças esperam a próxima maintenance window, evita downtime inesperado num `apply`

  tags = { Name = "sentinel-${var.environment}" }
}
