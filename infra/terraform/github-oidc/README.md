# github-oidc — autenticação do GitHub Actions na AWS

Cria o provider OIDC (`token.actions.githubusercontent.com`, um por conta) e
a IAM role `sentinel-gha-deploy` que `.github/workflows/deploy.yml` assume
via `aws-actions/configure-aws-credentials` — sem chaves de longa duração.

Roda **uma única vez por conta** (ou quando o nome do repo/org/environment
mudar). Usa o backend remoto já criado por `infra/terraform/bootstrap`.

## Uso

```bash
cd infra/terraform/github-oidc
terraform init -backend-config="bucket=<bucket do bootstrap>" -backend-config="region=us-east-1"
terraform apply
terraform output deploy_role_arn
```

Copie o `deploy_role_arn` para `vars.AWS_DEPLOY_ROLE_ARN` no environment
`production` do repositório (Settings > Environments > production).

## Permissões da role: AdministratorAccess, deliberado

Ver comentário em `main.tf` — compor uma policy mínima exata para tudo que
`infra/terraform/platform` provisiona (EC2/VPC, ECS, RDS, S3, SQS, IAM, EFS,
ELB, IoT, Glue, Athena, Logs, ServiceDiscovery, SecretsManager) é um esforço
grande demais para uma conta pessoal de piloto sem outras cargas de
trabalho. Revisitar se a conta crescer além deste projeto.

## Trust policy restrita ao environment `production`

A condição `token.actions.githubusercontent.com:sub` só libera para
workflows rodando no environment `production` deste repositório específico
— não qualquer branch/PR, não outro repositório.
