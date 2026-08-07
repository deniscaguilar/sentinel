variable "aws_region" {
  description = "Região AWS onde toda a plataforma é provisionada."
  type        = string
  default     = "us-east-1"
}

variable "environment" {
  description = "Nome do ambiente (usado em tags e nomes de recurso)."
  type        = string
  default     = "piloto"
}

variable "vpc_cidr" {
  description = "CIDR da VPC."
  type        = string
  default     = "10.20.0.0/16"
}

variable "az_count" {
  description = <<-EOT
    Quantidade de availability zones usadas (subnets públicas + privadas em
    cada uma). RNF do piloto explicitamente não exige Multi-AZ nas
    instâncias (RDS/ECS continuam de instância única) — isto é só a
    topologia de rede mínima que RDS/ALB exigem (>= 2 AZs).
  EOT
  type        = number
  default     = 2
}

variable "nat_gateway_count" {
  description = <<-EOT
    Quantos NAT Gateways criar (1 = econômico mas single point of failure
    de saída para a internet das subnets privadas; == az_count = uma por AZ,
    mais resiliente e mais caro). Default 1, adequado ao piloto (specs
    dizem explicitamente que HA Multi-AZ fica para a fase de expansão).
  EOT
  type        = number
  default     = 1
}

variable "ecs_task_cpu" {
  description = "CPU (unidades Fargate) default para cada serviço — ajustável por serviço em locals.tf se necessário."
  type        = number
  default     = 256
}

variable "ecs_task_memory" {
  description = "Memória (MiB) default para cada serviço — ajustável por serviço em locals.tf se necessário."
  type        = number
  default     = 512
}

variable "ecs_desired_count" {
  description = "Quantidade de tasks por serviço. Piloto = instância única (mesma premissa já usada no rate limiting em memória do auth-service)."
  type        = number
  default     = 1
}

variable "log_retention_days" {
  description = "Retenção dos CloudWatch Logs de cada serviço."
  type        = number
  default     = 14
}

variable "rds_instance_class" {
  description = "Classe da instância RDS. db.t4g.micro é o menor tamanho viável para o piloto (1 site, baixo volume)."
  type        = string
  default     = "db.t4g.micro"
}

variable "rds_allocated_storage_gb" {
  description = "Armazenamento inicial (GB) do RDS."
  type        = number
  default     = 20
}

variable "db_name" {
  description = "Nome do banco (um único banco, schema por serviço — specs/00-overview.md)."
  type        = string
  default     = "sentinel"
}

variable "db_master_username" {
  description = <<-EOT
    Usuário usado por TODOS os serviços Java (mesma simplificação já usada
    em desenvolvimento local/docker-compose — um usuário só, isolamento é
    por schema, não por permissão de banco). Ver README.md deste módulo
    para o racional completo de não criar um usuário por serviço.
  EOT
  type        = string
  default     = "sentinel"
}

variable "media_bucket_name" {
  description = "Nome do bucket S3 de mídia — precisa bater exatamente com sentinel.storage.s3.bucket do media-service (application.yml), não é arbitrário."
  type        = string
  default     = "sentinel-media-piloto"
}

variable "athena_results_bucket_name" {
  description = "Bucket de resultados de query do Athena — precisa bater com o prefixo de sentinel.analytics.athena.output-location do analytics-api-service."
  type        = string
  default     = "sentinel-athena-query-results"
}

variable "events_raw_bucket_name" {
  description = <<-EOT
    Bucket de eventos brutos particionados (specs/00-overview.md, "Dados de
    eventos... S3 particionado por site_id/date") consultado via Athena
    (RF05 do analytics-api-service). Nenhum serviço deste projeto escreve
    aqui ainda (bloqueio conhecido, specs/progress.md) — provisionado vazio,
    junto com a tabela do Glue Catalog, para a consulta não falhar por
    "tabela não existe"; fica vazio até um pipeline de ingestão real existir.
  EOT
  type        = string
  default     = "sentinel-events-raw"
}

variable "image_tag" {
  description = <<-EOT
    Tag usada nos ECR image URI de cada task definition. "latest" mantém o
    apply idempotente independente de qual serviço foi implantado por
    último — o deploy real (ver .github/workflows/deploy.yml) empurra a
    imagem nova para ":latest" e ":$${sha}" e força um novo deployment
    via `aws ecs update-service`, sem precisar re-aplicar Terraform a cada
    deploy de código.
  EOT
  type        = string
  default     = "latest"
}
