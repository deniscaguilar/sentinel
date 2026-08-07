terraform {
  required_version = ">= 1.15"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.58"
    }
  }

  # Diferente de bootstrap/, este módulo pode usar o backend remoto — já
  # existe a esta altura (infra/terraform/bootstrap aplicado primeiro).
  backend "s3" {
    key          = "sentinel/github-oidc.tfstate"
    use_lockfile = true
    encrypt      = true
  }
}
