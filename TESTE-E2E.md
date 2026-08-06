# Teste E2E — captura real (vídeo) até a nuvem

> **Atualização (05/08/2026)**: os 3 bugs reais encontrados (achados 1, 2 e 4)
> foram corrigidos e revalidados nesta mesma stack — ver
> [Correções aplicadas](#correções-aplicadas) no fim deste documento. O corpo
> do relatório abaixo foi mantido como o registro original do que foi
> observado antes da correção; os achados 1/2/4 têm uma nota de rodapé
> apontando para a seção de correção.

**Data**: 04-05/08/2026
**Objetivo**: subir toda a stack de nuvem via `docker-compose.yml`, cadastrar os
dados básicos necessários (site, câmera, gateway, regras de alerta), rodar o
`edge-agent` de verdade — captura de vídeo real, inferência YOLOX ONNX real,
publicação MQTT real — e confirmar que o evento percorre a cadeia inteira:
`edge-agent → event-ingestion-service → correlation-enrichment-service →
alerting-service`, com `media-service`/`analytics-api-service`/
`audit-compliance-service` verificados nas pontas.

O `edge-agent` não roda em ECS (arquitetura do projeto — ele roda no gateway
físico) e depende de duas peças que só existem na AWS real: o **AWS IoT Core**
(mTLS + roteamento MQTT→SQS) e um modelo YOLOX exportado para ONNX. Para este
teste, as duas foram simuladas localmente (detalhes na seção
[Infraestrutura simulada](#infraestrutura-simulada)) — todo o material de
apoio está em `e2e-test/` (`README.md` lá dentro tem o passo a passo
reprodutível completo).

## Resumo executivo

| | |
|---|---|
| Serviços de nuvem no ar | 9/9 Java + Postgres + LocalStack, todos `healthy` |
| Vídeo de entrada | `video.mp4` fornecido pelo usuário, 1280x720, 15fps, ~82s |
| Modelo de detecção | YOLOX-S ONNX oficial (Megvii-BaseDetection, release `0.1.1rc0`) — inferência **real**, não mockada |
| Eventos ingeridos | **2005** (1960 `person.count` + 45 `person.loitering`), 0 rejeitados |
| Incidentes correlacionados | **10** (5 `person.loitering`, 5 `person.count`) |
| Alertas enviados | **8** (`SENT`, canal email, via SNS simulado no LocalStack) |
| Achados | 4 bugs reais encontrados, **todos os 4 corrigidos e revalidados** (2 de contrato entre serviços, 1 de orquestração local, 1 de status HTTP) — ver [Correções aplicadas](#correções-aplicadas); limitações já conhecidas reconfirmadas |

## Infraestrutura simulada

```
video.mp4 --(cv2.VideoCapture)--> edge-agent (YOLOX ONNX real)
                                      |
                                      | MQTT/mTLS (certs self-signed de teste)
                                      v
                                 mosquitto (local, porta 8883)
                                      |
                                      | mqtt_sqs_bridge.py (assina os tópicos,
                                      | encaminha o payload bruto pra fila —
                                      | mesmo papel de uma regra do IoT Core)
                                      v
                              SQS (LocalStack) event-ingestion-inbound
                                      |
                                      v
                    event-ingestion-service -> correlation-enrichment-service
                                                       |
                                                       v
                                                alerting-service -> SNS (LocalStack)
```

- **Broker MQTT**: `eclipse-mosquitto:2`, mTLS obrigatório (`require_certificate
  true`), simulando o endpoint do AWS IoT Core que o `edge-agent` usa em
  produção (`mqtt_client.py` já faz `tls_set` incondicional).
- **Certificados**: CA + certs de servidor/cliente self-signed, gerados via
  `openssl` (válidos por 3 dias, nunca versionados).
- **Ponte MQTT→SQS**: script Python (`e2e-test/mqtt_sqs_bridge.py`) assinando
  `sites/+/events` e `gateways/+/health`, encaminhando o payload bruto para as
  filas correspondentes do LocalStack — reproduz só o roteamento de uma regra
  do IoT Core, sem nenhuma lógica de negócio. Essa ponte não existe em
  produção (lá quem faz isso é a regra do IoT Core, infraestrutura/IaC).
- **Modelo YOLOX**: baixado da release oficial do
  [Megvii-BaseDetection/YOLOX](https://github.com/Megvii-BaseDetection/YOLOX/releases/download/0.1.1rc0/yolox_s.onnx)
  (`yolox_s.onnx`, 640×640, confirmado compatível com o adapter
  `YoloxOnnxDetector` já existente no projeto — shapes de entrada/saída
  batem exatamente: `[1,3,640,640]` → `[1,8400,85]`). Esta é a primeira vez
  que o adapter é validado contra um modelo real (`specs/progress.md`
  registrava isso como pendente desde a sessão original do edge-agent).
- **Vídeo como câmera**: `RtspFrameSource` usa `cv2.VideoCapture(rtsp_url)` —
  aceita um caminho de arquivo local diretamente, sem precisar de um servidor
  RTSP de verdade. Ao chegar no fim do arquivo, a lógica de reconexão já
  existente reabre o mesmo arquivo, then loop natural.

## Cadastro de dados básicos

Via `curl` contra as APIs já implementadas (nenhum dado foi inserido direto
no banco, exceto o bootstrap do primeiro admin — que já é assim por design,
ver README do `auth-service`):

1. **auth-service**: primeiro usuário ADMIN via `INSERT` SQL (documentado no
   README do serviço), login em `POST /api/v1/auth/login` → JWT.
2. **camera-management-service**:
   `POST /api/v1/sites` → site "Agencia Piloto Centro"
   `POST /api/v1/gateways` → gateway `jetson-orin-nano-v1`
   `POST /api/v1/cameras` → câmera modelo "VIP 3230", zona cobrindo o frame
   inteiro
3. **correlation-enrichment-service**: `PATCH /api/v1/rules/person.loitering`
   — baixado `metadataMinValue` de 60s (default de produção) para 1s, só
   para o evento gerado por um vídeo curto conseguir cruzar o limiar de
   alerta dentro do teste. Também demonstra o RF04 daquele serviço (ajuste de
   regra sem redeploy).
4. **alerting-service**: `POST /api/v1/notification-rules` — regra para
   `person.loitering` no site, canal `email`.
5. **device-fleet-service**: `POST /api/v1/fleet/gateways/{id}/provision` —
   tentado (best-effort), falha esperada (ver Achados).

IDs gerados nesta sessão (site/gateway/câmera) estão em
`e2e-test/edge-agent-config.yaml`.

## Execução do edge-agent

Rodado como container Docker (mesma imagem de `services/edge-agent/Dockerfile`,
usada normalmente só para build/CI), com:
- `thresholds.loitering_seconds: 5.0` (produção usa 300s — reduzido só para
  caber num vídeo de ~82s)
- `thresholds.detection_confidence: 0.35` / `nms: 0.45` — **valores de
  produção, sem alteração**
- JWT de admin válido em `media_service.auth_token` (TTL de 15 minutos — teve
  que ser renovado mais de uma vez durante a sessão de teste manual)

Detecção real confirmada antes de rodar o pipeline inteiro: pessoas
detectadas com confiança 0.36–0.85 nos primeiros ~18s do vídeo (a pessoa sai
de quadro depois disso). O restante do vídeo não tem detecções — resultado
do conteúdo real do vídeo, não uma falha do modelo.

## Resultados observados por serviço

| Serviço | Endpoint verificado | Resultado |
|---|---|---|
| event-ingestion-service | `GET /api/v1/events` | 2005 eventos, 0 rejeitados (`GET /api/v1/events/rejected` vazio) |
| correlation-enrichment-service | `GET /api/v1/incidents?site_id=...` | 10 incidentes: 5× `person.loitering` (9 eventos cada, `alertedAt` preenchido), 5× `person.count` (392 eventos cada, nunca alerta — por design) |
| alerting-service | `GET /api/v1/alerts?site_id=...` | 8 alertas `status: SENT`, canal `email` |
| media-service | `GET /api/v1/media/{eventId}/view-url` | `404` para todos os eventos — nenhum upload foi confirmado (ver Achados, bug de contrato) |
| analytics-api-service | `GET /api/v1/analytics/summary` | `totalIncidents: 10`, `incidentsByType: {person.loitering: 5, person.count: 5}`, `totalAlerts: 8`, `alertsByStatus: {SENT: 8}` — agrega corretamente os três serviços de origem |
| analytics-api-service | `GET /api/v1/analytics/people-flow` | Série temporal com uma amostra por incidente `person.count`, contagem correta |
| analytics-api-service | `GET /api/v1/analytics/incidents/recent` | Lista os 10 incidentes, `mediaViewUrl: null` em todos (consistente com o bug de upload) |
| audit-compliance-service | `GET /api/v1/audit/log` | Vazio — **esperado**, nenhum serviço publica em `audit-inbound` ainda (limitação já registrada em `specs/progress.md`, não é novidade deste teste) |
| device-fleet-service | `POST .../provision` | Falha (ver Achados) — **esperado**, LocalStack Community não suporta IoT |

## Achados

### 1. Bug de contrato: media-service espera camelCase, edge-agent envia snake_case (corrigido — ver [Correções aplicadas](#correções-aplicadas))

`S3MediaUploader` (edge-agent) envia `{"event_id": "..."}` para
`POST /api/v1/media/upload-url`, mas `UploadUrlRequest` (media-service,
`infrastructure/web/dto/UploadUrlRequest.java:7`) espera `eventId`. O mesmo
vale para `/confirm` (`s3_key`/`size_bytes`/`content_type` vs
`s3Key`/`sizeBytes`/`contentType`). Nenhum serviço do projeto configura
naming strategy snake_case no Jackson (confirmado em sessão anterior,
`specs/progress.md`), então o campo chega `null` e a validação `@NotNull`
rejeita com `400`.

**Efeito observado**: todo evento que deveria gerar evidência
(`person.loitering`, `device_usage.detected`, `object.abandoned`) falha o
upload — confirmado em log real do `edge-agent`
(`MediaServiceUnavailableError: media-service recusou /api/v1/media/upload-url
(status=400)`) e no S3 do LocalStack (bucket `sentinel-media-piloto` vazio
após o teste). RF06 do edge-agent está **quebrado em produção** contra a
implementação real do media-service — as duas sessões que implementaram
esses serviços nunca foram validadas uma contra a outra antes deste teste.

**Correção necessária** (não aplicada nesta sessão — fora do escopo pedido):
ajustar `S3MediaUploader` para enviar os nomes de campo exatos que
`media-service` espera (`eventId`, `s3Key`, `sizeBytes`, `contentType`).

### 2. Bug de contrato: telemetria do edge-agent não bate com device-fleet-service (corrigido — ver [Correções aplicadas](#correções-aplicadas))

`MqttHealthReporter` (edge-agent) publica em `gateways/{gateway_id}/health`
com payload `{gateway_id, reported_at, cpu_percent, gpu_percent,
inference_fps, cameras: [...]}`. `TelemetryEnvelopeParser`
(device-fleet-service) espera o tópico
`sites/{site_id}/gateways/{gateway_id}/telemetry` com payload `{gateway_id,
cpu_pct, gpu_pct, fps, cameras_connected, timestamp}` — **nem o tópico nem os
nomes de campo batem**.

**Efeito observado** (com o payload real encaminhado pela ponte de teste,
sem transformação): `device-fleet-service` loga repetidamente
`IllegalArgumentException: campo obrigatório ausente na telemetria: timestamp`
e a mensagem nunca é confirmada (fica reprocessando indefinidamente na fila).
RF08 do edge-agent (telemetria de saúde) está **quebrado** contra RF02 do
device-fleet-service pelo mesmo motivo do achado 1 — sessões implementadas
isoladamente, nunca testadas uma contra a outra.

**Correção necessária** (não aplicada): alinhar tópico e payload em um dos
dois lados — o contrato de `device-fleet-service`
(`sites/{site_id}/gateways/{gateway_id}/telemetry`, definido explicitamente
"nesta sessão" segundo `specs/progress.md`) é o mais recente e mais
detalhado (inclui `site_id` no tópico), então provavelmente é o edge-agent
que precisa mudar — mas isso é uma decisão de produto/spec, não só técnica.

### 3. Bug de orquestração local: `docker-compose.yml` sem `depends_on` no auth-service (encontrado e corrigido nesta sessão)

`alerting-service`, `correlation-enrichment-service`, `media-service` e
`analytics-api-service` não tinham dependência explícita em `auth-service` no
`docker-compose.yml` (introduzido na sessão anterior de CI/CD). Em um
`docker compose up` do zero, isso é uma corrida: se esses serviços sobem
antes do `auth-service` responder, a busca da chave pública falha e, sem uma
tentativa periódica bem-sucedida, o serviço fica devolvendo `403` para toda
requisição indefinidamente.

**Corrigido nesta sessão**: adicionado `auth-service: condition:
service_healthy` explícito nos quatro serviços (`docker-compose.yml`).
Reproduzido o sintoma antes da correção (log:
`AuthServicePublicKeyProvider: Tentativa 1/5 ... Connection refused`, sem
nenhuma tentativa periódica de sucesso depois) e confirmado resolvido depois
(reiniciando os serviços afetados com o `auth-service` já saudável).

### 4. Bug menor: parâmetro obrigatório ausente retorna 403 em vez de 400 (corrigido — ver [Correções aplicadas](#correções-aplicadas))

`GET /api/v1/analytics/summary` e `/people-flow` sem os query params
obrigatórios `from`/`to` retornam `403 Forbidden` (corpo vazio, headers de
security padrão do Spring) em vez de `400 Bad Request`. O log do serviço
mostra a causa real:
`MissingServletRequestParameterException: Required request parameter 'from'
... is not present`, resolvida pelo `DefaultHandlerExceptionResolver` — mas o
status que chega ao cliente é 403, não 400. Efeito colateral de como o
Spring Security intercepta o forward interno para `/error` nesse serviço;
não investigado a fundo (fora do escopo desta sessão). Comportamento
confuso para quem consome a API (parece erro de permissão, não é).

### 5. Limitações já conhecidas, reconfirmadas (não são novidade)

- **device-fleet-service / AWS IoT**: `POST .../provision` falha porque o
  LocalStack Community não suporta o serviço IoT (já registrado em
  `specs/progress.md` na sessão original do `device-fleet-service`).
- **audit-compliance-service**: log vazio porque nenhum serviço publica em
  `audit-inbound` ainda (já registrado como bloqueio conhecido).
- **analytics-api-service / Athena**: não exercitado neste teste (RF05,
  consulta histórica) — já registrado como Ultimate-only no LocalStack.

### 6. Nota operacional: TTL do JWT (15 min) é curto para sessões de teste manual longas (resolvido para o edge-agent — ver [Melhorias de produção](#melhorias-de-produção))

Não era um bug — é o comportamento correto de RNF02 do `auth-service`. Mas
qualquer processo de vida longa (o gateway roda indefinidamente) precisava
reemitir o token manualmente. O edge-agent agora renova sozinho (ver seção
abaixo); o mesmo problema pode existir em outros consumidores de longa
duração do `auth-service` que ainda usem um access token estático — não
verificado nesta sessão.

## Limitações deste teste

- Câmera simulada por um arquivo de vídeo local, não uma câmera IP real via
  RTSP/ONVIF — a lógica de captura (`RtspFrameSource`) é a mesma, mas
  latência/instabilidade de rede reais não foram exercitadas.
- Broker MQTT e roteamento IoT Core→SQS simulados localmente — a integração
  real com AWS IoT Core (autenticação por Thing/certificado emitido pelo
  `device-fleet-service`, regra de roteamento via IaC) não foi validada.
- Apenas 1 câmera, 1 gateway, 1 site — não testa concorrência entre múltiplas
  câmeras/gateways nem os limites de RNF01 do `device-fleet-service`
  (20.000 gateways).

## Reproduzir

Passo a passo completo e comandos exatos em `e2e-test/README.md`.

## Correções aplicadas

Sessão de acompanhamento (05/08/2026) — os 3 bugs reais (achados 1, 2 e 4) e
o bug menor foram corrigidos e revalidados contra a mesma stack usada no
teste original. O achado 3 já tinha sido corrigido durante o próprio teste
original (ver acima).

### Achado 1 — media-service (camelCase)

`services/edge-agent/src/edge_agent/infrastructure/storage/s3_media_uploader.py`:
`_request_upload_url`/`_confirm_upload` passaram a enviar `eventId`, `s3Key`,
`sizeBytes`, `contentType` (e a ler `uploadUrl`/`s3Key` da resposta, que já
eram camelCase). Teste de regressão novo:
`tests/integration/storage/test_s3_media_uploader.py` (mocka `requests`,
sem rede real).

**Revalidado ao vivo**: reconstruída a imagem do edge-agent, rodado de novo
contra o mesmo vídeo. Antes: bucket `sentinel-media-piloto` vazio. Depois:

```
$ awslocal s3 ls s3://sentinel-media-piloto --recursive
2026-08-05 01:49:30  296908 media/018290fa-c2c8-462b-91a3-53f313e6d83e
2026-08-05 01:49:30  297409 media/10fdf46d-64b2-4ca0-8252-509fcfe8f5d2
... (9 arquivos no total, um por evento com evidência)
```

### Achado 2 — telemetria (tópico + payload)

`services/edge-agent/src/edge_agent/infrastructure/messaging/mqtt_health_reporter.py`:
`MqttHealthReporter` agora recebe `site_id` no construtor e publica em
`sites/{site_id}/gateways/{gateway_id}/telemetry` com payload
`{gateway_id, cpu_pct, gpu_pct, fps, cameras_connected, timestamp}`
(`timestamp` formatado terminando em `Z`, não `+00:00` —
`java.time.Instant.parse` não aceita o formato que `datetime.isoformat()`
produz por padrão). `main.py` atualizado para passar `config.site_id`. Teste
de regressão novo: `tests/integration/messaging/test_mqtt_health_reporter.py`.

**Revalidado ao vivo**: `e2e-test/mqtt_sqs_bridge.py` atualizado para o
tópico novo (`sites/+/gateways/+/telemetry`). Antes: `device-fleet-service`
logava `IllegalArgumentException: campo obrigatório ausente na telemetria:
timestamp` repetidamente. Depois, mesmo payload processado com sucesso —
chega até a regra de negócio correta:

```
device-fleet-service-1 | WARN ... IngestTelemetryUseCaseImpl : Telemetria
recebida de gateway não provisionado (c281e737-...) — descartada
```

("gateway não provisionado" é esperado neste teste — o `POST .../provision`
nunca teve sucesso porque o LocalStack Community não suporta IoT, limitação
já conhecida e não relacionada a este bug.)

### Achado 4 — analytics-api-service (403 em vez de 400)

`services/analytics-api-service/src/main/java/com/sentinel/analyticsapi/infrastructure/config/SecurityConfig.java`:
adicionado `/error` a `PUBLIC_ENDPOINTS`. Sem isso, o forward interno do
container para `/error` (usado pelo `DefaultHandlerExceptionResolver` ao
resolver `MissingServletRequestParameterException`) caía em
`anyRequest().authenticated()` e a Security Filter Chain sobrescrevia o
status correto (400) por 403 antes de chegar ao cliente.

**Revalidado ao vivo** (`mvn test`: 18/18 continuam passando):

```
$ curl -i ".../summary?site_id=..."           # sem from/to
HTTP/1.1 400
{"timestamp":"...","status":400,"error":"Bad Request","path":"/api/v1/analytics/summary"}

$ curl -i ".../summary?site_id=...&from=...&to=..."   # completo
HTTP/1.1 200                                            # sem regressão

$ curl -i ".../incidents/recent?site_id=..."            # sem Authorization
HTTP/1.1 403                                            # continua correto
```

### Não corrigido (fora do escopo desta sessão)

- Limitações da seção [5](#5-limitações-já-conhecidas-reconfirmadas-não-são-novidade)
  continuam sem correção — dependem de infraestrutura AWS real ou de
  serviços que ainda não publicam eventos, não são bugs de código.

## Melhorias de produção

Sessão de acompanhamento (05/08/2026), a partir de uma pergunta sobre como o
fluxo funcionaria contra uma câmera real em produção — 3 lacunas concretas
identificadas nessa conversa (não bugs achados por este teste, mas
requisitos reais de produção que o teste com vídeo local não exercitava).

### GPU/TensorRT no ONNX Runtime (RNF01, Jetson Orin Nano)

`YoloxOnnxDetector` rodava fixo em `CPUExecutionProvider`. Uma câmera **ao
vivo** não espera a inferência — se ela não acompanhar o FPS real, o
processamento vai atrasando (diferente de um arquivo, que só é lido no
próprio ritmo do processamento). Agora `providers` é configurável
(`model_providers` no `config.yaml`, novo campo em `GatewayConfig`), com
fallback: providers indisponíveis no `onnxruntime` instalado são ignorados
com log de aviso; se **nenhum** dos configurados estiver disponível,
`OnnxProviderUnavailableError` é lançado (falha explícita, não mascarada).
Default preserva o comportamento anterior (`["CPUExecutionProvider"]`,
sempre disponível). Testes novos:
`tests/unit/infrastructure/inference/test_yolox_detector.py`.

**Não validado contra GPU/TensorRT real** — o `onnxruntime` genérico do
PyPI usado neste projeto é CPU-only; no Jetson real, o JetPack da NVIDIA
fornece um build próprio com TensorRT/CUDA (fora do alcance desta sessão,
sem o hardware).

### Renovação automática do token do media-service (RF06)

Achado na prática durante o teste original (nota operacional 6): um access
token expira em 15min, mas o gateway roda indefinidamente. Novo adapter
`services/edge-agent/src/edge_agent/infrastructure/auth/refreshing_token_provider.py`
(`RefreshingTokenProvider`): guarda um **refresh token** (obtido uma vez,
login humano de uma conta de serviço) e chama
`POST /api/v1/auth/refresh` do `auth-service` — já existente, nenhuma
mudança no lado Java — pouco antes do access token expirar. Como o refresh
do `auth-service` é rotativo (revoga o token antigo a cada uso), o token
rotacionado é persistido em disco
(`storage.auth_refresh_token_path`, novo campo) para sobreviver a um
restart do edge-agent sem tentar reusar um refresh token já revogado.
`S3MediaUploader` passou a receber esse provider em vez de uma string
estática. Testes novos:
`tests/integration/auth/test_refreshing_token_provider.py` (6 casos:
primeira renovação, persistência, reuso antes de expirar, renovação de
novo perto de expirar, carregar token persistido em vez do bootstrap, erro
quando auth-service está fora do ar).

**Não revalidado ao vivo** contra o `auth-service` real desta sessão (só
testes automatizados com `requests` mockado) — o comportamento do endpoint
`/refresh` em si (rotação, revogação) já era coberto pelos testes do
próprio `auth-service` (ver `specs/progress.md`, sessão original).

### IaC da regra do AWS IoT Core

`infra/terraform/iot-rules/` (novo — primeira IaC deste repositório): duas
`aws_iot_topic_rule` + a IAM role/policy que o IoT Core assume para
publicar em SQS, substituindo em produção a ponte manual
(`e2e-test/mqtt_sqs_bridge.py`) usada só para este teste local. Assume que
as filas SQS já existem (`data "aws_sqs_queue"` por nome, mesma fase de
piloto de `deploy.yml` — infra provisionada fora do Terraform por ora).
Detalhes de uso em `infra/terraform/iot-rules/README.md`.

**Validado**: `terraform fmt`, `terraform init` (baixou o provider
`hashicorp/aws` real, `~> 6.58`) e `terraform validate` rodados localmente,
todos limpos. `terraform plan` chega a autenticar contra a AWS de verdade
(erro `InvalidClientTokenId` com credenciais fake, confirmando que a
configuração é semanticamente válida) — **não aplicado contra uma conta
AWS real**, sem acesso a uma nesta sessão.
