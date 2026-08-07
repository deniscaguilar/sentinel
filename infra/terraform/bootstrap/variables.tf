variable "aws_region" {
  description = "Região AWS onde o bucket de state será criado."
  type        = string
  default     = "us-east-1"
}

variable "state_bucket_name" {
  description = <<-EOT
    Nome do bucket S3 que guarda o state remoto do Terraform (platform e
    iot-rules). Nomes de bucket S3 são globalmente únicos — o default
    provavelmente já está em uso por outra conta; ajuste antes de aplicar.
  EOT
  type        = string
  default     = "sentinel-terraform-state"
}
