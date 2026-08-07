#!/usr/bin/env bash
# Destrói tudo que infra/terraform/platform criou — uso MANUAL, para encerrar
# um ciclo de teste sem deixar recursos com custo recorrente (NAT Gateway,
# ALB, ECS Fargate, RDS) rodando à toa. Ver apply.sh/README.md deste
# diretório.
#
# Desabilita deletion_protection do RDS antes do destroy — sem isso, o
# destroy falha no meio do caminho (RDS não deixa apagar uma instância com
# essa proteção ligada, ver rds.tf). force_destroy/force_delete nos buckets
# S3 e repositórios ECR (ver s3.tf/ecr.tf) já resolvem o equivalente para
# esses dois recursos — não precisam de tratamento manual aqui.
#
# ATENÇÃO: isso apaga o banco Postgres (um snapshot final é tirado
# automaticamente antes, ver rds.tf "final_snapshot_identifier" — mas o
# snapshot também tem custo de storage se você nunca mais olhar ele de
# novo) e todos os objetos dos buckets S3 (media, resultados do Athena,
# eventos brutos). Não há como desfazer via Terraform depois de rodar.
#
# Uso:
#   ./destroy.sh
#   AWS_REGION=us-west-2 ./destroy.sh
#   TF_STATE_BUCKET=meu-bucket ./destroy.sh
set -euo pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

: "${TF_ENVIRONMENT:=piloto}"
AWS_REGION="${AWS_REGION:-$(aws configure get region 2>/dev/null || echo us-east-1)}"
TF_STATE_BUCKET="${TF_STATE_BUCKET:-$(terraform -chdir=../bootstrap output -raw state_bucket_name 2>/dev/null || true)}"

if [ -z "$TF_STATE_BUCKET" ]; then
  echo "Não consegui descobrir o bucket de state a partir de infra/terraform/bootstrap." >&2
  echo "Defina TF_STATE_BUCKET=<nome-do-bucket> manualmente." >&2
  exit 1
fi

ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"
DB_IDENTIFIER="sentinel-${TF_ENVIRONMENT}"

echo "Conta AWS:        $ACCOUNT_ID"
echo "Região:           $AWS_REGION"
echo "Bucket de state:  $TF_STATE_BUCKET"
echo "Environment:      $TF_ENVIRONMENT"
echo
echo "!!! Isso vai DESTRUIR toda a infraestrutura do piloto (VPC, ECS, RDS," \
     "ALB, S3, SQS, IAM, EFS, regras do IoT Core). !!!"
echo

terraform init \
  -backend-config="bucket=$TF_STATE_BUCKET" \
  -backend-config="region=$AWS_REGION"

if aws rds describe-db-instances --db-instance-identifier "$DB_IDENTIFIER" >/dev/null 2>&1; then
  echo "Desabilitando deletion_protection do RDS ($DB_IDENTIFIER) antes do destroy..."
  aws rds modify-db-instance \
    --db-instance-identifier "$DB_IDENTIFIER" \
    --no-deletion-protection \
    --apply-immediately >/dev/null
  echo "Aguardando a instância confirmar a mudança..."
  aws rds wait db-instance-available --db-instance-identifier "$DB_IDENTIFIER"
fi

# Sem -auto-approve por padrão: terraform destroy pede confirmação
# interativa antes de apagar infra real.
terraform destroy \
  -var="aws_region=$AWS_REGION" \
  -var="environment=$TF_ENVIRONMENT" \
  "$@"
