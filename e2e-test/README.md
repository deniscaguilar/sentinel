# Teste E2E manual — captura real → nuvem

Material de apoio para o teste E2E documentado em `TESTE-E2E.md` (raiz do
repo). Não é parte do docker-compose principal nem dos serviços em produção —
simula localmente as duas peças que só existem na AWS (AWS IoT Core: roteamento
MQTT → SQS) e no gateway físico (câmera RTSP real).

## Conteúdo

- `mosquitto.conf` — broker MQTT local com mTLS (porta 8883), simula o
  endpoint do AWS IoT Core.
- `mqtt-certs/` — CA + certificados de servidor/cliente self-signed, **gerados
  localmente e não versionados** (`.gitignore`). Regenerar com o bloco de
  comandos abaixo antes de reproduzir o teste.
- `mqtt_sqs_bridge.py` + `Dockerfile.bridge` — assina os tópicos que o
  edge-agent publica (`sites/+/events`, `sites/+/gateways/+/telemetry`) e
  encaminha o payload bruto para as filas SQS do LocalStack, sem
  transformação — o mesmo papel de uma regra simples do IoT Core. Em
  produção, isso é substituído pela IaC real em
  `infra/terraform/iot-rules/`.
- `edge-agent-config.yaml` — configuração do gateway apontando para um vídeo
  local (em vez de RTSP real) e para o broker acima. Contém os IDs de
  site/gateway/câmera já cadastrados via API antes do teste — ajuste se
  recriar os dados.
- `docker-compose.e2e-test.yml` — overlay que soma ao `docker-compose.yml`
  principal.

## Reproduzir

```bash
# 1. Certificados de teste (self-signed, válidos por 3 dias)
cd e2e-test/mqtt-certs
openssl genrsa -out ca.key 2048
openssl req -x509 -new -nodes -key ca.key -sha256 -days 3 -out ca.crt -subj "/CN=sentinel-e2e-test-ca"
for name in server client bridge; do
  openssl genrsa -out $name.key 2048
  openssl req -new -key $name.key -out $name.csr -subj "/CN=$name"
  openssl x509 -req -in $name.csr -CA ca.crt -CAkey ca.key -CAcreateserial -out $name.crt -days 3 -sha256
  rm $name.csr
done
cd ../..

# 2. Modelo YOLOX ONNX (34MB, não versionado)
curl -sSL -o services/edge-agent/models/yolox_s.onnx \
  https://github.com/Megvii-BaseDetection/YOLOX/releases/download/0.1.1rc0/yolox_s.onnx

# 3. Stack de nuvem completa
docker compose up -d --build

# 4. Cadastrar site/gateway/câmera/regras via API — ver TESTE-E2E.md, seção
#    "Cadastro de dados básicos", e ajustar e2e-test/edge-agent-config.yaml
#    com os IDs retornados.

# 5. Broker + ponte
export E2E_VIDEO_PATH=/caminho/para/video.mp4
docker compose -f docker-compose.yml -f e2e-test/docker-compose.e2e-test.yml \
  up -d --build mosquitto mqtt-bridge

# 6. Login uma única vez (POST /api/v1/auth/login) e colar o refreshToken
#    (não o accessToken) em edge-agent-config.yaml, campo
#    media_service.auth_refresh_token, antes do passo 7. Diferente da
#    primeira versão deste teste, não precisa mais renovar manualmente a
#    cada 15min — RefreshingTokenProvider (edge-agent) troca por um access
#    token e renova sozinho antes de expirar (ver TESTE-E2E.md, correções
#    aplicadas).

# 7. edge-agent
docker compose -f docker-compose.yml -f e2e-test/docker-compose.e2e-test.yml \
  up --build edge-agent
```

## Por que uma ponte e não AWS IoT Core de verdade

`device-fleet-service`/`event-ingestion-service` recebem eventos de uma fila
SQS para onde uma regra do AWS IoT Core roteia mensagens MQTT — essa regra é
infraestrutura (IaC), não código de nenhum serviço (ver
`specs/progress.md`, bloqueios conhecidos do `device-fleet-service`). Não há
IoT Core local nem emulado pelo LocalStack Community. A ponte deste diretório
reproduz só o comportamento de roteamento (tópico → fila), sem nenhuma lógica
de negócio.

## Achado (corrigido): telemetria não batia com o contrato do device-fleet-service

`MqttHealthReporter` publicava em `gateways/{gateway_id}/health` com nomes de
campo diferentes do que `TelemetryEnvelopeParser` do `device-fleet-service`
espera — corrigido: agora publica em
`sites/{site_id}/gateways/{gateway_id}/telemetry` com o payload
`{gateway_id, cpu_pct, gpu_pct, fps, cameras_connected, timestamp}`. A ponte
já assina o tópico novo. Ver `TESTE-E2E.md` para o achado original e a
confirmação da correção.
