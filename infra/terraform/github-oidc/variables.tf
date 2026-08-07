variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "github_org" {
  description = "Dono do repositório no GitHub (usuário ou organização)."
  type        = string
  default     = "deniscaguilar"
}

variable "github_repo" {
  type    = string
  default = "sentinel"
}

variable "github_environment" {
  description = <<-EOT
    Environment do GitHub (Settings > Environments) ao qual a trust policy
    fica restrita — precisa bater com o `environment:` usado nos jobs de
    .github/workflows/deploy.yml. Sem isso, QUALQUER workflow deste repo
    (não só deploy.yml) poderia assumir a role.
  EOT
  type        = string
  default     = "production"
}

variable "deploy_role_name" {
  type    = string
  default = "sentinel-gha-deploy"
}
