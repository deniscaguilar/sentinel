terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.58"
    }
  }

  # Configuração parcial — valores reais (bucket/region) vêm de
  # infra/terraform/bootstrap (rodado uma única vez, ver README.md) via
  # `terraform init -backend-config=backend.hcl` (local) ou
  # `-backend-config="bucket=..." -backend-config="region=..."` (CI, ver
  # .github/workflows/deploy.yml). use_lockfile usa o locking nativo do
  # backend S3 (Terraform >= 1.11) — não depende de DynamoDB.
  backend "s3" {
    key          = "sentinel/platform.tfstate"
    use_lockfile = true
    encrypt      = true
  }
}
