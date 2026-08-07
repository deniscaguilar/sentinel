# Bootstrap do backend remoto do Terraform — precisa rodar ANTES de
# infra/terraform/platform/ e infra/terraform/iot-rules/ (que passam a usar
# este bucket/tabela como backend "s3"). Problema do ovo-e-galinha: este
# módulo usa state LOCAL (não pode referenciar o backend que ele mesmo cria)
# — é o único módulo deste repositório que funciona assim, e só precisa
# rodar uma vez por conta/ambiente, não a cada deploy.
#
# Uso:
#   cd infra/terraform/bootstrap
#   terraform init
#   terraform apply
#   # copie os outputs para o bloco backend "s3" dos outros dois módulos

terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.58"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

resource "aws_s3_bucket" "terraform_state" {
  bucket = var.state_bucket_name

  lifecycle {
    prevent_destroy = true
  }
}

resource "aws_s3_bucket_versioning" "terraform_state" {
  bucket = aws_s3_bucket.terraform_state.id
  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "terraform_state" {
  bucket = aws_s3_bucket.terraform_state.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

resource "aws_s3_bucket_public_access_block" "terraform_state" {
  bucket                  = aws_s3_bucket.terraform_state.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# Sem tabela DynamoDB para lock: o locking via DynamoDB está deprecated
# desde o Terraform 1.11 (confirmado na documentação oficial antes de
# escrever este módulo) — desde a 1.10 (experimental) / 1.11 (estável) o
# backend "s3" tem locking nativo via `use_lockfile = true` no bloco
# backend dos outros dois módulos, usando conditional writes no próprio
# bucket acima. Nenhum recurso adicional necessário.
