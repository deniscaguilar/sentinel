#!/usr/bin/env sh
# Executado automaticamente pelo LocalStack no boot (montado em
# /etc/localstack/init/ready.d/). Cria os recursos que os serviços esperam
# encontrar já existentes — nenhum serviço Java cria suas próprias filas/buckets
# em runtime, então isso precisa existir antes deles subirem.
set -eu

REGION=us-east-1

create_queue() {
  awslocal sqs create-queue --queue-name "$1" --region "$REGION" >/dev/null
  echo "sqs queue ok: $1"
}

create_queue event-ingestion-inbound
create_queue event-ingestion-dead-letter
create_queue correlation-enrichment-inbound
create_queue alerting-inbound
create_queue alerting-dead-letter
create_queue audit-inbound
create_queue device-fleet-telemetry-inbound
create_queue device-fleet-rollout-ack-inbound

awslocal s3 mb "s3://sentinel-media-piloto" --region "$REGION" >/dev/null
echo "s3 bucket ok: sentinel-media-piloto"

echo "LocalStack init concluído (SQS + S3). Athena e IoT não são suportados no"
echo "LocalStack Community — device-fleet-service (IoT) e analytics-api-service"
echo "(Athena) sobem, mas essas integrações específicas não funcionam localmente"
echo "(ver specs/progress.md, sessões device-fleet-service/analytics-api-service)."
