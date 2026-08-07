output "oidc_provider_arn" {
  value = aws_iam_openid_connect_provider.github.arn
}

output "deploy_role_arn" {
  description = "Cole em vars.AWS_DEPLOY_ROLE_ARN no environment production do GitHub."
  value       = aws_iam_role.deploy.arn
}
