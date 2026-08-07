# OIDC provider (um por conta, nao por repo) + a IAM role que
# .github/workflows/deploy.yml assume via aws-actions/configure-aws-credentials.
# Sem chaves de longa duracao - o token do GitHub Actions e trocado por
# credenciais temporarias via sts:AssumeRoleWithWebIdentity.

resource "aws_iam_openid_connect_provider" "github" {
  url            = "https://token.actions.githubusercontent.com"
  client_id_list = ["sts.amazonaws.com"]
  # GitHub esta na lista de CAs confiaveis da propria AWS - o thumbprint
  # informado abaixo fica no state mas nao e usado para validar a conexao
  # (confirmado na documentacao do provider aws_iam_openid_connect_provider,
  # nao assumido de memoria). Valor real do certificado da GitHub mesmo
  # assim, nao um placeholder, caso esse comportamento mude no futuro.
  thumbprint_list = ["6938fd4d98bab03faadb97b34396831e3780aea1"]
}

data "aws_iam_policy_document" "deploy_assume_role" {
  statement {
    actions = ["sts:AssumeRoleWithWebIdentity"]

    principals {
      type        = "Federated"
      identifiers = [aws_iam_openid_connect_provider.github.arn]
    }

    condition {
      test     = "StringEquals"
      variable = "token.actions.githubusercontent.com:aud"
      values   = ["sts.amazonaws.com"]
    }

    # Restrito ao environment "production" deste repo especifico - sem
    # isso, qualquer workflow de qualquer branch/PR deste repo poderia
    # assumir a role.
    condition {
      test     = "StringLike"
      variable = "token.actions.githubusercontent.com:sub"
      values   = ["repo:${var.github_org}/${var.github_repo}:environment:${var.github_environment}"]
    }
  }
}

resource "aws_iam_role" "deploy" {
  name               = var.deploy_role_name
  assume_role_policy = data.aws_iam_policy_document.deploy_assume_role.json
}

# AdministratorAccess (nao uma policy minima composta) - decisao deliberada
# para esta conta pessoal de piloto: terraform apply em infra/terraform/platform
# gerencia EC2/VPC, ECS, RDS, S3, SQS, IAM (cria/anexa outras roles - por si
# so already exige permissao proxima de admin, ja que IAM:* permite
# escalonamento de privilegio), EFS, ELB, IoT, Glue, Athena, Logs,
# ServiceDiscovery, SecretsManager. Compor uma policy minima exata para
# tudo isso e um exercico grande, tipicamente iterado por tentativa e erro
# (AccessDenied durante apply) - nao vale o esforco numa conta pessoal de
# piloto sem outros usuarios. Revisitar se a conta passar a ter outras
# cargas de trabalho alem deste projeto.
resource "aws_iam_role_policy_attachment" "deploy_admin" {
  role       = aws_iam_role.deploy.name
  policy_arn = "arn:aws:iam::aws:policy/AdministratorAccess"
}
