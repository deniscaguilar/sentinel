#!/usr/bin/env bash
# Aplica infra/terraform/platform contra a conta AWS das credenciais ativas
# no shell (aws configure / variáveis de ambiente). Script auxiliar para uso
# MANUAL fora do deploy.yml (ex.: testar uma mudança de infra localmente
# antes de commitar) — não é chamado por nenhum workflow.
#
# ATENÇÃO: este módulo cria recursos com custo recorrente por hora (NAT
# Gateway, ALB, ECS Fargate — nenhum dos três é coberto pelo Free Tier).
# Ver infra/terraform/platform/README.md antes de rodar. Fluxo recomendado
# para teste pontual: aplicar, testar, rodar destroy.sh — não deixar no ar.
#
# Uso:
#   ./apply.sh                                  # usa a região/bucket detectados
#   AWS_REGION=us-west-2 ./apply.sh             # sobrescreve a região
#   TF_STATE_BUCKET=meu-bucket ./apply.sh       # sobrescreve o bucket de state
#   ./apply.sh -auto-approve                    # repassa flags extras pro terraform apply
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

: "${TF_ENVIRONMENT:=piloto}"
AWS_REGION="${AWS_REGION:-$(aws configure get region 2>/dev/null || echo us-east-1)}"
TF_STATE_BUCKET="${TF_STATE_BUCKET:-$(terraform -chdir=../bootstrap output -raw state_bucket_name 2>/dev/null || true)}"

if [ -z "$TF_STATE_BUCKET" ]; then
  echo "Não consegui descobrir o bucket de state a partir de infra/terraform/bootstrap." >&2
  echo "Rode 'terraform apply' lá primeiro, ou defina TF_STATE_BUCKET=<nome-do-bucket> manualmente." >&2
  exit 1
fi

ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"

echo "Conta AWS:        $ACCOUNT_ID"
echo "Região:           $AWS_REGION"
echo "Bucket de state:  $TF_STATE_BUCKET"
echo "Environment:      $TF_ENVIRONMENT"
echo
echo "Isso vai criar/atualizar recursos com custo recorrente (NAT Gateway," \
     "ALB, ECS Fargate, RDS). Revise o plano antes de confirmar."
echo

terraform init \
  -backend-config="bucket=$TF_STATE_BUCKET" \
  -backend-config="region=$AWS_REGION"

# Sem -auto-approve por padrão: terraform apply pede confirmação
# interativa ("yes") antes de mexer em infra real — passe -auto-approve
# você mesmo (via "$@") se quiser pular isso conscientemente (ex.: CI).
terraform apply \
  -var="aws_region=$AWS_REGION" \
  -var="environment=$TF_ENVIRONMENT" \
  "$@"
