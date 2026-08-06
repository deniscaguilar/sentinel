# iot-rules — regras do AWS IoT Core

Cria as duas regras do IoT Core Rules Engine que substituem, em produção, a
ponte manual usada só para teste local
(`e2e-test/mqtt_sqs_bridge.py`, ver `TESTE-E2E.md`):

| Tópico MQTT | Fila SQS destino | Consumidor |
|---|---|---|
| `sites/+/events` | `event-ingestion-inbound` (padrão) | `event-ingestion-service` (RF01) |
| `sites/+/gateways/+/telemetry` | `device-fleet-telemetry-inbound` (padrão) | `device-fleet-service` (RF02) |

## Pré-requisitos

- As duas filas SQS **já precisam existir** — este módulo não as cria (`data
  "aws_sqs_queue"`, lookup por nome), consistente com a fase atual do piloto
  (infra provisionada fora do Terraform, ver `.github/workflows/deploy.yml`).
  Se os nomes usados nos serviços forem diferentes do default, ajuste
  `events_queue_name`/`telemetry_queue_name`.
- Credenciais AWS configuradas no ambiente onde `terraform apply` roda (ex.:
  `AWS_PROFILE`, ou a mesma OIDC role usada em `deploy.yml` se rodar via
  GitHub Actions no futuro — não integrado a nenhum workflow ainda).
- O provisionamento do certificado/Thing por gateway (RF01 do
  `device-fleet-service`) é feito pela aplicação em runtime, via API do
  device-fleet-service — **não** faz parte deste módulo.

## Uso

```bash
cd infra/terraform/iot-rules
terraform init
terraform plan   # revisar antes de aplicar
terraform apply
```

Variáveis mais comuns (ver `variables.tf` para a lista completa):

```bash
terraform apply \
  -var="aws_region=us-east-1" \
  -var="events_queue_name=event-ingestion-inbound" \
  -var="telemetry_queue_name=device-fleet-telemetry-inbound"
```

## Não validado contra uma conta AWS real

Sintaxe e schema conferidos contra a documentação atual do provider
`hashicorp/aws` (~> 6.58) e `terraform validate` rodado localmente — mas
nunca aplicado contra uma conta AWS real (sem acesso a uma nesta sessão).
Revisar o `plan` com atenção antes do primeiro `apply` em produção,
especialmente os nomes das filas.
