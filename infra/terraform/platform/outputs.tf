output "alb_dns_name" {
  description = "DNS publico do ALB - prefixe com o path do servico desejado (ex.: http://<isto>/api/v1/auth/login)."
  value       = aws_lb.public.dns_name
}

output "dashboard_url" {
  description = "URL do dashboard (rota catch-all do ALB, sem HTTPS ainda - ver RNF02 de specs/11-dashboard-spec.md)."
  value       = "http://${aws_lb.public.dns_name}/"
}

output "ecs_cluster_name" {
  value = aws_ecs_cluster.main.name
}

output "ecr_repository_urls" {
  description = "URL de cada repositorio ECR - usado por .github/workflows/deploy.yml para nomear a imagem a publicar."
  value = merge(
    { for name, repo in aws_ecr_repository.services : name => repo.repository_url },
    { dashboard = aws_ecr_repository.dashboard.repository_url },
  )
}

output "rds_endpoint" {
  value = aws_db_instance.main.endpoint
}

output "rds_master_secret_arn" {
  description = "Secret do Secrets Manager com as credenciais do RDS (gerenciado pela AWS, manage_master_user_password)."
  value       = aws_db_instance.main.master_user_secret[0].secret_arn
}

output "sqs_queue_urls" {
  value = { for name, queue in aws_sqs_queue.queues : name => queue.url }
}
