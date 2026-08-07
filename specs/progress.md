# Progresso — Sentinel (fase: piloto)

> Esqueleto de pastas (Clean Architecture nos serviços Java, estrutura de camadas
> no `edge-agent`) já foi gerado em `services/*`, incluindo dependências específicas
> já adicionadas nos `pom.xml` conforme cada spec (JWT no auth-service, AWS SDK v2
> — SQS/SNS/S3/IoT/Athena — nos demais, conforme aplicável). "Status" abaixo se
> refere à implementação da lógica de negócio de cada spec, não à criação de pastas
> ou pom.xml. Ver `CLAUDE.md` na raiz antes de começar qualquer sessão.

Atualizar este arquivo ao final de cada sessão do Claude Code. Status possíveis:
`não iniciado` · `em andamento` · `concluído` · `testado`

Ordem de implementação definida em `00-overview.md`.

| # | Serviço | Spec | Status | Docs verificadas | Última atualização | Observações |
|---|---|---|---|---|---|---|
| 1 | auth-service | `09-auth-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 02/08/2026) | 06/08/2026 | RF01-RF05 e RNF01-RNF03 implementados; 46 testes passando (unit + integração com Testcontainers). Multi-tenant leve adicionado em 06/08/2026 — ver log de decisões |
| 2 | camera-management-service | `02-camera-management-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 06/08/2026 | RF01-RF05 e RNF01-RNF02 implementados; 22 testes passando (unit + integração/aceitação com Testcontainers, incluindo teste de performance RF04 < 100ms). Multi-tenant leve adicionado em 06/08/2026 — ver log de decisões |
| 3 | event-ingestion-service | `04-event-ingestion-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 03/08/2026 | RF01-RF06 e RNF02 implementados; 9 testes passando (unit + aceitação com Testcontainers, Postgres + LocalStack SQS). RNF01 (<500ms) não tem teste automatizado de latência (ver log de decisões) |
| 4 | edge-agent | `01-edge-agent-spec.md` | testado | sim (edge-agent libs — 03/08/2026) | 03/08/2026 | RF01-RF08 implementados (RF04 como snapshot, não clipe de vídeo — ver log de decisões); 28 testes passando (unit em domain/application + integração com fakes/disco real, sem hardware). Execução real em câmera RTSP/broker MQTT/Jetson não validada nesta sessão (sem acesso a esse hardware) |
| 5 | media-service | `05-media-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 03/08/2026 | RF01-RF05 e RNF01-RNF02 implementados; 17 testes passando (unit + aceitação com Testcontainers, Postgres + LocalStack S3) |
| 6 | correlation-enrichment-service | `06-correlation-enrichment-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 06/08/2026 | RF01-RF06 e RNF01-RNF02 implementados; 21 testes passando (unit + aceitação com Testcontainers, Postgres + LocalStack SQS). `GET /api/v1/rules` adicionado em 06/08/2026 para o dashboard — ver log de decisões |
| 7 | alerting-service | `07-alerting-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 06/08/2026 | RF01-RF05 e RNF01-RNF02 implementados; 11 testes passando (unit + aceitação com Testcontainers, Postgres + LocalStack SQS/SNS). `GET /api/v1/notification-rules` adicionado em 06/08/2026 para o dashboard — ver log de decisões |
| 8 | device-fleet-service | `03-device-fleet-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 06/08/2026 | RF01-RF05 e RNF01-RNF02 implementados; 24 testes passando (unit + aceitação com Testcontainers, Postgres + LocalStack SQS; AWS IoT Device Management/Data Plane substituídos por fakes nos testes — LocalStack community não suporta esses serviços, ver log de decisões). `GET /api/v1/fleet/status` ganhou filtro opcional `site_id` em 06/08/2026 para o dashboard — ver log de decisões |
| 9 | analytics-api-service | `08-analytics-api-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 03/08/2026 | RF01-RF05 implementados como camada de agregação somente leitura (sem tabelas/JPA próprias — ver Log de decisões); 18 testes passando (11 unit de usecase + 7 de aceitação com stubs HTTP para correlation-enrichment-service/alerting-service/media-service e fake para Athena) |
| 10 | audit-compliance-service | `10-audit-compliance-service-spec.md` | testado | sim (Spring Boot 4.1.0 / Java 25 — 03/08/2026) | 03/08/2026 | RF01-RF04 e RNF01-RNF02 implementados; 11 testes passando (unit de usecase + aceitação com Testcontainers, Postgres + LocalStack SQS + stubs HTTP via HttpServer para media-service/event-ingestion-service). RF03 depende de dois endpoints novos (media-service e event-ingestion-service) ainda não implementados no lado deles — ver Bloqueios conhecidos |
| 11 | dashboard | `11-dashboard-spec.md` | testado | sim (Next.js 16.3.0 / React 19.2.8 / TypeScript 5.9.3 / Node 24 LTS / Tailwind 4.3.3 — 06/08/2026) | 07/08/2026 | RF01-RF12 e RNF01-RNF06 implementados (11 telas + proxy de sessão); todas as 9 telas + login + logout + 8 mutações via Server Action (incl. reverse-engineering do encoding progressive-enhancement do React pra reproduzir via curl) testadas contra o stack completo com dados reais, incluindo isolamento por tenant e gating de role (VISUALIZADOR bloqueado na UI e pelo backend). `ci.yml` builda/testa (`test-dashboard` + `docker-build`); `deploy.yml` ainda não — falta a infra ECS/ECR dele. Sem browser real disponível nesta sessão — interatividade client-side (dropdown de site, polling de consulta histórica, formulário de login com JS) não testada visualmente, só por leitura de código e pelo fallback HTML puro (que É o que foi testado via curl) |

"Docs verificadas": marcar `sim (Spring Boot 4.1.0 / Java 25 — dd/mm/aaaa)` ou
`sim (edge-agent libs — dd/mm/aaaa)` na primeira sessão de cada serviço. Sessões
seguintes do mesmo serviço podem pular a verificação — ver `CLAUDE.md`.

## Checklist por serviço (copiar ao iniciar cada um)

- [ ] Ler `00-overview.md` + spec do serviço
- [ ] Se for a primeira sessão deste serviço (linha "Docs verificadas" = não):
      verificar documentação atual de Spring Boot 4.1.0/Java 25 (ou libs do
      edge-agent) e marcar a coluna quando concluído
- [ ] Estrutura do projeto (Maven/Java ou Python, conforme spec)
- [ ] Modelo de dados implementado
- [ ] Endpoints/consumidores da seção "Requisitos funcionais"
- [ ] Critérios de aceite do spec validados manualmente
- [ ] Deploy de teste em ECS Fargate (ou execução local no gateway, no caso do edge-agent)
- [ ] Atualizar este arquivo com status `testado`

## Log de decisões durante a implementação

Registrar aqui qualquer desvio do spec original, com data e motivo — evita
divergência entre o que está documentado e o que foi de fato implementado.

```
[data] [serviço] [decisão/desvio] [motivo]
```

```
02/08/2026 auth-service Confirmado Spring Boot 4.1.0 (Spring Framework 7.0.8, Spring
  Security 7.1.0) e Java 25 GA via busca na documentação oficial antes de gerar
  código, conforme exigido para a primeira sessão do serviço.

02/08/2026 auth-service jjwt atualizado de 0.12.6 (fixado no pom.xml original) para
  0.13.0 — versão estável mais recente, sem mudanças de API que afetassem o uso
  planejado (builder/parser RS256).

02/08/2026 auth-service Spring Boot 4.1 migrou para Jackson 3 (groupId
  tools.jackson.core, pacote tools.jackson.*, não com.fasterxml.jackson.*).
  Afeta qualquer código que injete ObjectMapper diretamente (usado no filtro de
  rate limiting para serializar ProblemDetail). Documentação pública ainda não
  deixava isso claro; descoberto ao compilar.

02/08/2026 auth-service Autoconfiguração do Flyway foi extraída para o módulo
  dedicado spring-boot-starter-flyway em Spring Boot 4.1 — apenas flyway-core
  no pom.xml não é suficiente (migrations não rodavam silenciosamente, sem
  nenhum log de erro). Ajustado pom.xml.

02/08/2026 auth-service Testcontainers 2.x (usado pelo BOM do Spring Boot 4.1)
  renomeou os artefatos Maven dos módulos (ex.: junit-jupiter ->
  testcontainers-junit-jupiter, postgresql -> testcontainers-postgresql). Os
  nomes de pacote/classe Java permaneceram os mesmos.

02/08/2026 auth-service TestRestTemplate foi movido para o módulo
  spring-boot-resttestclient (pacote org.springframework.boot.resttestclient),
  exige a anotação @AutoConfigureTestRestTemplate explícita no teste e a
  dependência spring-boot-restclient (RestTemplateBuilder) no classpath de
  teste — antes era autoconfigurado implicitamente por @SpringBootTest.

02/08/2026 auth-service RF03 implementado como endpoint de distribuição da chave
  pública (GET /api/v1/auth/public-key) em vez de um endpoint síncrono de
  validação — RNF02 pede explicitamente validação local via chave pública para
  evitar chamada síncrona a cada requisição dos demais serviços.

02/08/2026 auth-service Refresh token com rotação: cada /refresh bem-sucedido
  revoga o token antigo e emite um novo par. Vai além do mínimo de RF05, mas é
  prática padrão de segurança para revogação e evita reuso de tokens vazados.

02/08/2026 auth-service Rate limiting (RNF03) implementado em memória (janela
  fixa por IP), sem Redis/store distribuído — suficiente para o piloto (1
  instância ECS Fargate, sem auto-scaling horizontal). Revisitar se o serviço
  passar a rodar em múltiplas instâncias.

02/08/2026 auth-service UserDetailsServiceAutoConfiguration excluída no
  @SpringBootApplication — sem isso, o Spring Boot gerava e logava uma senha
  aleatória para um usuário em memória não utilizado a cada startup (a
  autenticação é inteiramente própria, via JWT).

02/08/2026 auth-service RF04 (CRUD de usuários) implementado exatamente com os
  três endpoints listados no spec (GET/POST /users, PATCH /users/{id}/role) —
  não há endpoint de exclusão/desativação de usuário no spec, então não foi
  criado. Se for necessário desativar contas no futuro, precisa de spec update.

02/08/2026 auth-service Bootstrap do primeiro usuário admin não tem endpoint
  público (todos os endpoints de /users exigem role admin — dependência
  circular). Para o piloto, o primeiro admin é inserido manualmente via SQL
  (instruções no README do serviço) — RF04 continua restrito a admin como
  especificado.

03/08/2026 camera-management-service Confirmado Spring Boot 4.1.0 (lançado
  em 10/06/2026), Hibernate Validator 9.1, Flyway 12.4.0 bundled e Hibernate
  ORM 7 (confirmado em runtime: 7.4.1.Final) via busca na documentação oficial
  antes de gerar código. jjwt mantido em 0.13.0 (mesma versão do auth-service,
  ainda a mais recente estável).

03/08/2026 camera-management-service RNF02 implementado com validação local
  do JWT via chave pública obtida do auth-service (GET
  /api/v1/auth/public-key, RF03 daquele serviço) — sem chamada síncrona por
  requisição. A chave é buscada no startup (com novas tentativas
  configuráveis via sentinel.security.jwt.fetch-retry-*) e, se todas
  falharem, o serviço sobe mesmo assim (escritas ficam 401/403 até uma
  tentativa periódica a cada 60s ter sucesso) — leituras (GET) continuam
  funcionando normalmente, já que RNF02 exige autenticação apenas para
  escritas. sentinel.security.jwt.public-key-path permite apontar para um
  arquivo local (usado nos testes) e evita depender de rede.

03/08/2026 camera-management-service Endpoints além dos "principais" listados
  no spec: PUT /api/v1/sites/{id}, PUT /api/v1/cameras/{id} e PUT
  /api/v1/gateways/{id} foram adicionados para completar o CRUD exigido por
  RF01-RF03 (o spec só listava os endpoints mais usados). GET
  /api/v1/cameras/{id}/status-history foi adicionado para expor o histórico
  do RF05, que não tinha endpoint explícito no spec. Não foi criado DELETE
  para nenhum recurso — Site e Camera já têm campo de status (RF01/RF02),
  então "remoção" no piloto é modelada como mudança de status
  (INATIVO/INATIVA), seguindo o mesmo precedente do auth-service de não
  implementar exclusão além do que o spec pede.

03/08/2026 camera-management-service Campo "zones" (RF02, polígonos em JSON)
  mapeado como String no domínio e persistido em coluna jsonb via Hibernate
  @JdbcTypeCode(SqlTypes.JSON) sobre String — confirmado que esse mapeamento
  faz passthrough do JSON bruto sem serialização dupla. Nos DTOs da API,
  "zones" é aceito/retornado como string contendo JSON serializado (não como
  objeto aninhado), para manter os DTOs simples no piloto; pode evoluir para
  um tipo estruturado quando o front-end de configuração de zonas existir.

03/08/2026 event-ingestion-service Confirmado Spring Boot 4.1.0 / Java 25
  (reaproveitando a checagem já feita nas sessões de auth-service e
  camera-management-service) e, especificamente para este serviço, a versão
  do AWS SDK v2 BOM (2.29.0 fixado originalmente no pom.xml estava
  desatualizado — atualizado para 2.50.2, confirmado via
  maven-metadata.xml do Maven Central, não por busca na documentação).

03/08/2026 event-ingestion-service json-schema-validator atualizado de 1.5.1
  (fixado no pom.xml original) para 3.0.6 — versão estável mais recente.
  Rejeitei os resumos do WebFetch/WebSearch sobre a API 3.x por
  inconsistência entre si (nomes de classe diferentes em buscas
  repetidas) e confirmei a API real baixando o jar via
  "mvn dependency:get" e inspecionando as classes com javap: a API pública
  mudou de JsonSchemaFactory/JsonSchema/ValidationMessage (1.x) para
  SchemaRegistry/Schema/Error (3.x), e o tipo JsonNode usado nas
  assinaturas é tools.jackson.databind.JsonNode (Jackson 3), compatível
  com o Jackson 3 do Spring Boot 4.1 usado no projeto.

03/08/2026 event-ingestion-service Confirmado (também via inspeção de jar,
  não documentação) que o Jackson 3 NÃO tem módulo de anotações próprio —
  @JsonProperty e afins continuam vindo de
  com.fasterxml.jackson.annotation.* (artefato jackson-annotations 2.x),
  mesmo em um projeto Jackson-3-first como este. Só jackson-core/databind/
  dataformat migraram para o groupId/pacote tools.jackson.*. Vale para
  qualquer serviço deste projeto que declare DTOs com anotações Jackson.

03/08/2026 event-ingestion-service Sem spring-cloud-aws no pom.xml (só
  software.amazon.awssdk:sqs cru) — RF01 implementado com um poller próprio
  (SqsEventConsumer) em vez de @SqsListener: uma virtual thread dedicada faz
  long-polling (Java 25, virtual threads estáveis) e submete cada mensagem
  a um Executors.newVirtualThreadPerTaskExecutor() para processamento
  paralelo. spring.threads.virtual.enabled=true habilitado no
  application.yml.

03/08/2026 event-ingestion-service "received_at" do envelope é sempre
  sobrescrito por este serviço com o instante em que a mensagem foi
  recebida do SQS de entrada, nunca aceito do payload do produtor — é este
  serviço que representa a "porta de entrada na nuvem" referida pelo
  contrato do envelope (specs/00-overview.md), e o edge-agent (ainda não
  implementado) não tem como saber esse instante antecipadamente.

03/08/2026 event-ingestion-service RF02 ("schema específico do event_type")
  implementado com um arquivo de JSON Schema por event_type em
  src/main/resources/schemas/metadata/ — atualmente todos são placeholders
  (`{"type": "object"}`) porque specs/01-edge-agent-spec.md (ainda não
  implementado) não detalha o shape de "metadata" por tipo de evento. Cada
  arquivo já existe como ponto de extensão independente por event_type;
  revisar quando o edge-agent for implementado e o contrato de metadata
  for detalhado.

03/08/2026 event-ingestion-service RF05 (dead-letter) implementado com as
  duas partes sugeridas pelo spec: persistência em rejected_events (Modelo
  de dados, consultável via RF06) E publicação em uma fila SQS de
  dead-letter dedicada com o motivo da rejeição — a redação do RF05 ("vão
  para uma fila de dead-letter") não é satisfeita só pela tabela.

03/08/2026 event-ingestion-service rejected_events.payload é jsonb
  (Modelo de dados do spec), mas alguns motivos de rejeição (payload SQS
  corrompido/não-JSON) geram um payload que não é JSON válido — nesse caso
  o texto bruto é reencodado como uma string JSON (via ObjectMapper) antes
  de persistir, para não violar a coluna jsonb.

03/08/2026 event-ingestion-service RawEvent.id é o próprio event_id gerado
  pelo edge-agent (chave primária de raw_events) — save() é idempotente
  (existsById antes de inserir) para tolerar redelivery do SQS de entrada
  (at-least-once). Uma redelivery pode causar republicação duplicada na
  fila interna do correlation-enrichment-service; isso é aceitável porque
  "Deduplicação de eventos fica no correlation-enrichment-service" (fora de
  escopo deste spec) já existe exatamente para absorver essa redundância
  inerente a filas SQS, não seu significado de dedup de negócio.

03/08/2026 event-ingestion-service CameraValidationClient (RF03) distingue
  "camera-management-service respondeu que a câmera não existe/está
  inativa" (200 OK com valid=false — tratado como rejeição de negócio,
  persistida em rejected_events) de "não consegui falar com o
  camera-management-service" (timeout/conexão recusada/5xx — lança
  CameraValidationUnavailableException, propagada sem tratamento para que
  o SQS não confirme a mensagem, RNF02). Cache local de ~60s (RF03) evita
  sobrecarregar o camera-management-service.

03/08/2026 event-ingestion-service Diferente do camera-management-service,
  não há restrição por role nos endpoints REST (RF06) — o spec deste
  serviço não define papéis para os endpoints de debug/uso interno
  (GET /api/v1/events e /rejected), então a SecurityConfig exige apenas um
  JWT válido (authenticated(), qualquer role), sem hasAnyRole.

03/08/2026 event-ingestion-service RNF01 (<500ms) não tem teste automatizado
  de latência (diferente do teste de performance do RF04 do
  camera-management-service) — a arquitetura suporta o requisito
  estruturalmente (virtual threads por mensagem, cache local de ~60s no
  RF03 evitando chamada síncrona repetida, sem I/O bloqueante
  desnecessário), mas não foi medido. Revisitar se a expansão do piloto
  tornar esse requisito crítico o suficiente para justificar um teste de
  carga dedicado.

03/08/2026 edge-agent Confirmado via PyPI: opencv-python-headless 5.0.0.93
  (OpenCV 5.0 lançado em 06/06/2026 — primeira major release desde a série
  4.x iniciada em 2018; quebras de compatibilidade são em C++17/API C
  legada, não afetam a API Python de VideoCapture/imread usada aqui),
  paho-mqtt 2.1.0 (já era o mínimo fixado no pyproject.toml original, segue
  atual). Verificação feita antes de gerar código, conforme exigido para a
  primeira sessão do serviço.

03/08/2026 edge-agent boto3 removido do pyproject.toml (estava fixado como
  dependência mínima >=1.35 no scaffold original). RF06 usa URL
  pré-assinada obtida do media-service e upload via PUT HTTP simples
  (`requests`) — não há operação de SDK AWS em nenhum ponto do fluxo, e o
  edge-agent não deve guardar credenciais AWS de longa duração (a única
  credencial de nuvem no gateway é o certificado mTLS do MQTT/IoT Core).
  Adicionado `requests` e `psutil` (telemetria de CPU, RF08) como novas
  dependências, ambos confirmados na versão estável mais recente (requests
  2.34.2, psutil 7.2.2).

03/08/2026 edge-agent YOLOX (RF02) não instalado via pip como pacote de
  modelo/treino. O pacote oficial `yolox` no PyPI e o repositório
  Megvii-BaseDetection/YOLOX estão sem releases desde 0.3.0 (abril/2022) e
  sem dependências declaradas. O fork ativamente mantido `pixeltable-yolox`
  0.4.2 (Apache-2.0, confirmado) depende de `opencv-python` (variante com
  GUI), que conflita com `opencv-python-headless` já usado por
  infrastructure.capture — ambos publicam o módulo `cv2` e não podem
  conviver de forma confiável no mesmo ambiente. Optou-se por
  `onnxruntime` 1.28.0 (confirmado), consumindo um modelo YOLOX já
  exportado para ONNX (`tools/export_onnx.py` do repositório oficial,
  Apache 2.0 — export é etapa de build, fora do runtime do edge-agent).
  Pré/pós-processamento (letterbox resize, decodificação de grid, NMS)
  reimplementado em `infrastructure/inference/yolox_detector.py` seguindo o
  algoritmo do demo oficial `demo/ONNXRuntime/onnx_inference.py`. Essa
  escolha também é mais alinhada a RNF01 (Jetson Orin Nano) — evita a
  dependência pesada de torch/torchvision só para inferência. Não validado
  contra um arquivo .onnx real nesta sessão (sem modelo/hardware
  disponível) — revisitar antes de uso em produção.

03/08/2026 edge-agent RF02 (zonas): o schema de configuração
  (specs/01-edge-agent-spec.md) não distingue "zona de contagem" de "área
  restrita" — cada zona configurada por câmera é usada tanto para
  `person.count` (contagem por zona) quanto para `person.loitering`
  (permanência). `person.count` só é publicado quando a contagem é maior
  que zero (evita tempestade de eventos de zona vazia a cada frame
  processado); sem zonas configuradas, emite um único evento com
  `zone_id: null` cobrindo o frame inteiro.

03/08/2026 edge-agent RF03 (confidence do envelope): para `person.count` e
  `device_usage.detected`, `confidence` é a média/valor da(s) detecção(ões)
  brutas envolvidas. Para `person.loitering` e `object.abandoned`
  (derivados de um sinal de tempo, não de uma detecção pontual),
  `confidence` é fixado em 1.0 — é uma regra de negócio cruzando um limiar,
  não uma confiança de modelo.

03/08/2026 edge-agent RF04 implementado como snapshot (frame único em
  JPEG), não como clipe de vídeo de 5-15s — o spec permite ambos
  ("clipe curto... ou snapshot"). Um clipe de vídeo real exige um buffer
  circular de frames alimentado continuamente, independente da cadência de
  inferência amostrada do RF02 (a cada 3-5 frames) — escopo maior, não
  implementado nesta sessão. `person.count` nunca gera evidência (não é um
  incidente); os outros 3 event_types geram.

03/08/2026 edge-agent `received_at` do envelope (campo obrigatório no
  schema validado pelo event-ingestion-service, ver
  event-envelope-schema.json daquele serviço) é sempre preenchido pelo
  edge-agent com o mesmo valor de `detected_at` — o event-ingestion-service
  já sobrescreve esse campo com o instante de recebimento no SQS (decisão
  registrada na sessão daquele serviço), então o valor aqui é só um
  placeholder que satisfaz a validação de schema no transporte MQTT.

03/08/2026 edge-agent `media_ref` é sempre `null` no evento publicado via
  MQTT — RF06 é upload assíncrono (enfileirado localmente antes do envio,
  RF04/RF07), então o `s3_key` só existe depois da publicação do evento.
  Consumidores devem correlacionar mídia por `event_id` via
  `GET /api/v1/media/{event_id}/view-url` (RF03 do media-service), não pelo
  `media_ref` do envelope. O upload em si segue o contrato real do
  media-service (specs/05-media-service-spec.md): `POST
  /api/v1/media/upload-url` -> PUT no S3 -> `POST /api/v1/media/confirm`.
  O token de autenticação (JWT) é recebido pronto via configuração; este
  adapter não implementa renovação de token — revisitar se sessões longas
  do gateway expirarem o token.

03/08/2026 media-service Reaproveitada a confirmação de Spring Boot 4.1.0/Java 25
  já feita nas sessões de auth-service/camera-management-service/
  event-ingestion-service no mesmo dia (Jackson 3, spring-boot-starter-flyway,
  artefatos Testcontainers renomeados, TestRestTemplate movido para
  spring-boot-resttestclient). Verificação nova, específica desta sessão:
  AWS SDK v2 BOM 2.50.2 (mesma versão já confirmada no event-ingestion-service,
  reconfirmada via maven-metadata.xml do Maven Central) e a API do
  S3Presigner (presignPutObject/presignGetObject com
  PutObjectPresignRequest/GetObjectPresignRequest, PresignedRequest.url()/
  .expiration()) e o enum StorageClass.GLACIER_IR, ambos confirmados via
  "mvn dependency:get" + javap no jar software.amazon.awssdk:s3:2.50.2 (não
  por busca em documentação) antes de gerar código.

03/08/2026 media-service RF01 não persiste nada em media_files — o endpoint
  upload-url apenas gera a chave S3 determinística (media/{event_id}, um
  único arquivo de mídia por evento, com índice único em event_id) e a URL
  pré-assinada de PUT; o registro em media_files só é criado no RF02
  (confirm), exatamente como a redação do spec descreve ("registrar metadado
  após upload confirmado").

03/08/2026 media-service RF02 (confirm) é idempotente: uma segunda
  confirmação para o mesmo event_id reaproveita o id existente e sobrescreve
  os demais campos (upsert), em vez de lançar erro de duplicidade — cobre o
  caso de o edge-agent reenviar a confirmação após perder o ack de uma
  primeira tentativa bem-sucedida.

03/08/2026 media-service RF04 usa dois prazos configuráveis como
  java.time.Duration (não inteiro de dias) — sentinel.media.retention.
  transition-after e .delete-after — para permitir testar o mecanismo com
  prazos de segundos no teste de aceitação, conforme pede o critério de
  aceite ("validar mecanismo, não prazo real"; uma regra de lifecycle nativa
  do S3 só opera em granularidade de dias, o que inviabilizaria um teste
  automatizado determinístico). expires_at é calculado uma única vez no
  confirm (uploaded_at + delete-after) e persistido — a exclusão compara
  esse valor já congelado com "now" (prazo estável por arquivo, não
  recalculado se a config mudar depois); a transição para armazenamento
  arquival não tem coluna própria no schema do spec, então seu limiar
  (uploaded_at <= now - transition-after) é recalculado a cada execução do
  job.

03/08/2026 media-service "Mover para classe de armazenamento mais barata"
  (RF04) implementado via self-copy no S3 (CopyObjectRequest com mesma
  origem/destino, storageClass=GLACIER_IR) disparado por um job agendado
  na aplicação (RetentionScheduler -> ApplyRetentionPolicyUseCase), não só
  por uma lifecycle rule nativa do S3 configurada via IaC — decisão
  necessária para que o critério de aceite ("lifecycle policy testada com
  regra de poucos dias") seja de fato verificável em um teste automatizado.

03/08/2026 media-service Diferente de camera-management-service (onde GETs
  são públicos), TODO endpoint de media-service exige autenticação: imagem/
  vídeo de pessoas é dado pessoal mesmo sem biometria (mesma razão de
  negócio do RF05/LGPD). upload-url e confirm (escrita do edge-agent):
  ADMIN ou OPERADOR. view-url (leitura por dashboard/analytics-api-service):
  qualquer role autenticada. DELETE (RF05, exclusão por compliance/LGPD):
  restrito a ADMIN — mais sensível que uma escrita comum.

03/08/2026 media-service DTOs da API usam camelCase (uploadUrl, s3Key,
  eventId, expiresIn, ...), não o snake_case do exemplo ilustrativo em
  specs/05-media-service-spec.md — consistente com a convenção já
  estabelecida pelos DTOs de camera-management-service e
  event-ingestion-service (nenhum serviço do projeto configura naming
  strategy snake_case no Jackson).

03/08/2026 media-service Bug de Spring Data JPA encontrado e corrigido:
  um método de delete derivado customizado (deleteByEventId) lançava
  TransactionRequiredException ("No EntityManager with actual transaction
  available") ao ser chamado — diferente dos métodos herdados de
  JpaRepository (transacionais via SimpleJpaRepository), uma query de
  delete derivada customizada precisa de @Transactional explícito no método
  do repositório. Vale para qualquer outro serviço deste projeto que
  declare um deleteBy... customizado.

03/08/2026 media-service Pacote infrastructure/storage/ criado para o
  adapter de S3 (implementa MediaStoragePort) — não é um dos quatro
  subpacotes listados em architecture-patterns.md (persistence/web/
  messaging/config), mas segue o mesmo papel que messaging/ tem para
  filas, e usa a mesma convenção de nome já adotada pelo edge-agent
  (infrastructure/storage/ para o mesmo tipo de dependência externa, S3).
  Não viola a regra de dependência.

03/08/2026 edge-agent Execução real (câmera RTSP, broker MQTT/IoT Core,
  hardware Jetson) não foi validada nesta sessão — sem acesso a esse
  hardware/rede. Os critérios de aceite do spec que dependem de hardware
  físico (stream estável por 24h, taxa de falso positivo real, sobrevivência
  a queda de internet de 1h, consumo de CPU/GPU sob carga) continuam
  pendentes de validação manual em campo; o que foi validado nesta sessão
  foi a lógica de negócio (domain/application, 28 testes) e a integração
  com disco local (fila de eventos/uploads).

03/08/2026 correlation-enrichment-service Reaproveitada a confirmação de
  Spring Boot 4.1.0/Java 25 já feita nas sessões anteriores no mesmo dia
  (Jackson 3, spring-boot-starter-flyway, artefatos Testcontainers
  renomeados, TestRestTemplate movido para spring-boot-resttestclient, AWS
  SDK v2 BOM 2.50.2). Nenhuma verificação nova específica desta sessão foi
  necessária — o serviço não introduz nenhuma dependência além das já
  confirmadas em event-ingestion-service/media-service (SQS, JPA, Security,
  JWT, Flyway).

03/08/2026 correlation-enrichment-service RF02 (dedup) e RF03 (agrupamento
  em incident) implementados como um único mecanismo, não dois separados: um
  evento é correlacionado ao incidente OPEN mais recente do mesmo
  tipo/site/câmera se estiver dentro de rule_configs.dedup_window_seconds em
  relação ao último evento absorvido (Incident.isCorrelatable); caso
  contrário, abre um novo incidente. O exemplo do RF02 ("mesmo objeto
  abandonado a cada frame não vira N incidentes") e o do RF03 ("pessoa parada
  por período contínuo = 1 incidente") descrevem o mesmo comportamento por
  ângulos diferentes.

03/08/2026 correlation-enrichment-service Incident.metadata modelado como
  Map<String,Object> no domínio (não como string JSON opaca, diferente de
  RawEvent.metadata no event-ingestion-service) — é sempre a metadata do
  evento mais recente absorvido pelo incidente. Necessário porque RF04
  precisa inspecionar campos específicos (ex.: stationary_seconds) para
  decidir elegibilidade de alerta; Map<String,Object> usa só java.util, não
  viola a regra de dependência do domain (sem Jackson/Spring/JPA).

03/08/2026 correlation-enrichment-service RF04 (alert_threshold) modelado de
  forma genérica: {minEventCount, metadataField, metadataMinValue}. Elegível
  quando event_count >= minEventCount E (metadataField ausente OU o valor
  numérico desse campo na metadata do evento mais recente >= 
  metadataMinValue). Regras padrão inseridas via migration V1 (ajustáveis
  via PATCH /api/v1/rules/{event_type} sem redeploy, RNF01):
  object.abandoned (stationary_seconds >= 120, janela 30s), person.loitering
  (duration_seconds >= 60, janela 30s), restricted_area.breach/
  device_usage.detected/queue.detected (qualquer evento já alerta, janelas
  10-30s). person.count usa minEventCount = Integer.MAX_VALUE (nunca
  alerta) — mesma razão de negócio da decisão do edge-agent de que
  person.count não gera evidência/incidente acionável, é só uma métrica
  periódica.

03/08/2026 correlation-enrichment-service Colunas/tabelas além do "Modelo de
  dados" literal do spec, mesmo precedente de extensão já usado em
  media-service: incidents.alerted_at (timestamptz nullable) — o spec não
  tem coluna dedicada para "já foi publicado como alerta" e sem ela RF05
  republicaria o mesmo incidente a cada novo evento correlacionado.
  incident_events ganhou um id uuid PK técnico (o spec só lista
  incident_id/event_id) para simplificar o mapeamento JPA, com unique
  constraint (incident_id, event_id) preservando a semântica do spec.

03/08/2026 correlation-enrichment-service RF05 (publicar para o
  alerting-service): specs/07-alerting-service-spec.md ainda não foi
  implementado e não detalha o shape da mensagem, só diz "fila de
  incidentes do correlation-enrichment-service" como entrada. Contrato
  definido nesta sessão — fila SQS "alerting-inbound", corpo JSON
  {incident_id, incident_type, site_id, camera_id, first_event_at,
  last_event_at, event_count, metadata}. Revisitar/ajustar quando
  alerting-service for implementado.

03/08/2026 correlation-enrichment-service Bug de concorrência encontrado e
  corrigido durante o teste de aceitação: processar mensagens SQS em
  paralelo (uma virtual thread por mensagem, mesmo padrão do
  event-ingestion-service, usado aqui para atender RNF02 — "processamento
  assíncrono não pode bloquear a fila de ingestão") pode fazer duas
  mensagens do mesmo tipo/site/câmera lerem o mesmo incidente OPEN
  simultaneamente e uma sobrescrever o incremento de event_count da outra
  (lost update) — reproduzido no teste de aceitação (3 eventos em sequência
  viravam 2 no incidente, não 3). Corrigido com
  pg_advisory_xact_lock(hashtext), escopado à transação, adquirido no início
  de IncidentRepositoryAdapter.correlate() antes do find-or-create — serializa
  o find-or-create por (event_type, site_id, camera_id) entre mensagens
  concorrentes sem serializar o processamento de eventos de câmeras/tipos
  diferentes. Por causa disso, IncidentRepositoryPort.correlate() ficou como
  uma única operação atômica (recebe ValidatedEvent + RuleConfig, não um
  Incident já decidido) em vez de um find seguido de um save separados.

03/08/2026 correlation-enrichment-service Toda a API exige autenticação
  (mesma razão de negócio do media-service: incidentes referem-se a
  detecções sobre pessoas — loitering, invasão de área restrita etc., mesmo
  sem biometria). Leitura (GET /incidents, RF06): ADMIN/OPERADOR/
  VISUALIZADOR. PATCH /api/v1/rules/{event_type} (RF04, muda comportamento
  de alerta sem redeploy): ADMIN/OPERADOR, mesmo critério de "escrita" dos
  demais serviços.

03/08/2026 alerting-service Reaproveitada a confirmação de Spring Boot
  4.1.0/Java 25 e AWS SDK v2 BOM 2.50.2 já feita nas sessões anteriores no
  mesmo dia (Jackson 3, spring-boot-starter-flyway, artefatos Testcontainers
  renomeados, TestRestTemplate movido para spring-boot-resttestclient).
  Verificação nova, específica desta sessão (SNS ainda não usado por nenhum
  outro serviço do projeto): API de software.amazon.awssdk:sns:2.50.2
  confirmada via "mvn dependency:get" + javap no jar (não documentação) —
  achado importante descrito na próxima entrada.

03/08/2026 alerting-service SNS não publica diretamente para um endereço de
  e-mail — PublishRequest.Builder só aceita topicArn (tópico), targetArn
  (endpoint de push) ou phoneNumber (SMS), confirmado via javap. RF03 (envio
  de e-mail) implementado com um tópico SNS dedicado por destinatário: o
  adapter (SnsEmailNotificationSender) cria o tópico (CreateTopic, nome
  determinístico a partir do e-mail sanitizado) e garante a inscrição
  (Subscribe, protocol=email) de forma idempotente antes de cada Publish —
  CreateTopic/Subscribe com os mesmos parâmetros não duplicam recursos na
  AWS. Uma inscrição nova fica "PendingConfirmation" até o destinatário
  clicar no link de confirmação enviado por e-mail — RNF01 (30s) foi
  interpretado como o tempo até o Publish ter sucesso, não até a confirmação
  humana da inscrição (fora do controle deste serviço). Revisitar se o
  volume de destinatários crescer o suficiente para justificar tópicos
  compartilhados com subscription filter policies em vez de um tópico por
  destinatário.

03/08/2026 alerting-service RF03 (abstração de canal): NotificationSenderPort
  declara channel() + send(NotificationMessage); UseCaseConfig injeta
  List<NotificationSenderPort> (todos os beans Spring que implementam a
  interface) e monta um Map<NotificationChannel, NotificationSenderPort> em
  uma classe de configuração, passado como Map puro para o usecase (POJO,
  sem depender de Spring) — adicionar webhook/SMS no futuro é só registrar
  um novo bean, sem tocar em ProcessIncidentUseCaseImpl. NotificationChannel
  já tem os valores WEBHOOK/SMS (fora de escopo do piloto): uma regra criada
  para esses canais é aceita pela API, mas falha no envio por não ter sender
  registrado (mesmo caminho de erro de uma falha de entrega comum — RNF02).

03/08/2026 alerting-service RNF02 (retry com backoff + dead-letter)
  implementado dentro do usecase, não via redelivery nativo do SQS: até 3
  tentativas de envio com backoff exponencial (500ms/1s/2s, RetryPolicy) —
  se todas falharem, o Alert é persistido com status FAILED (RF04) e
  publicado na fila SQS "alerting-dead-letter" (mesmo padrão de duas partes
  já usado no RF05 do event-ingestion-service). A mensagem de entrada
  (alerting-inbound) é sempre apagada após o processamento, mesmo em caso de
  falha de envio — diferente do padrão "deixa na fila para reprocessar" do
  event-ingestion-service/correlation-enrichment-service, porque aqui a
  falha já foi tratada e registrada de forma durável (FAILED + dead-letter);
  reenfileirar geraria retries duplicados por cima dos já feitos dentro do
  usecase. Uma exceção só chega ao consumidor (SqsIncidentConsumer) em caso
  de falha de processamento antes de decidir o resultado (ex.: mensagem
  malformada), aí sim a mensagem permanece para reprocessamento.

03/08/2026 alerting-service Alert.status só tem SENT/FAILED (sem PENDING) —
  diferente do que o nome "status" sugere no Modelo de dados do spec, mas
  como o processamento de um incidente é síncrono dentro da mensagem SQS
  (sem etapa assíncrona intermediária), o alerta só é persistido depois que
  o resultado do envio (com retries) já é conhecido.

03/08/2026 alerting-service notification_rules ganhou um id uuid PK técnico
  (o spec só lista site_id/incident_type/channel/recipients) com unique
  constraint (site_id, incident_type, channel) — mesmo precedente de
  extensão já usado em correlation-enrichment-service/media-service.
  recipients (text[] no spec) mapeado como String[] via
  @JdbcTypeCode(SqlTypes.ARRAY) do Hibernate 7 (confirmado disponível via
  javap no hibernate-core 7.4.1.Final desta sessão) — primeira vez que um
  serviço deste projeto usa um array nativo do Postgres via JPA.

03/08/2026 alerting-service RF05 (acknowledged_by): obtido do subject do JWT
  autenticado (Authentication#getName(), mesmo claim usado como "sub" pelos
  demais serviços), não de um campo no corpo da requisição — evita que um
  usuário reconheça um alerta em nome de outro.

03/08/2026 alerting-service Toda a API exige autenticação (mesma razão de
  negócio dos demais serviços — alertas referem-se a incidentes sobre
  pessoas). Leitura (GET /api/v1/alerts, RF04): ADMIN/OPERADOR/VISUALIZADOR.
  Reconhecimento (PATCH .../acknowledge, RF05) e cadastro de regra (POST
  /api/v1/notification-rules, RF02): ADMIN/OPERADOR, mesmo critério de
  "escrita" dos demais serviços. UserDetailsServiceAutoConfiguration
  excluída (mesmo ajuste do auth-service/camera-management-service/
  event-ingestion-service) — sem ela, o Spring Boot gerava e logava uma
  senha aleatória para um usuário em memória não utilizado a cada startup.

03/08/2026 device-fleet-service Reaproveitada a confirmação de Spring Boot
  4.1.0/Java 25 já feita nas sessões anteriores no mesmo dia. Verificação
  nova, específica desta sessão: API de software.amazon.awssdk:iot e
  :iotdataplane confirmada via "mvn dependency:get" + javap nos jars (não
  documentação) — CreateThing/CreateKeysAndCertificate/
  AttachThingPrincipal/CreatePolicy/AttachPolicy/DescribeEndpoint (iot) e
  Publish (iotdataplane) têm a assinatura esperada, sem surpresas em
  relação ao conhecimento prévio da API. BOM do AWS SDK v2 atualizado de
  2.29.0 (fixado originalmente) para 2.50.3 — confirmado via
  maven-metadata.xml do Maven Central; uma versão (patch) à frente do
  2.50.2 usado pelos demais serviços porque uma release nova saiu no
  intervalo entre as sessões do mesmo dia.

03/08/2026 device-fleet-service Achado importante desta sessão: o
  LocalStack community (4.14.0, testado localmente) NÃO oferece os
  serviços "iot"/"iotdata" — eles nem aparecem na lista de serviços do
  endpoint /_localstack/health (nem como "disabled"), diferente de
  sqs/sns/s3 usados pelos demais serviços; são recursos exclusivos do
  LocalStack Pro. Por isso RF01 (registro de Thing/certificado) e RF04
  (publicação de comando via IoT Data Plane) não podem ser exercitados
  contra um LocalStack real em teste de aceitação — IotDeviceRegistryPort
  e IotCommandPublisherPort são substituídos por fakes via
  @TestConfiguration (DeviceFleetAcceptanceTest.FakeIotConfig) nos testes
  automatizados. A integração real com a AWS IoT Device Management não foi
  validada nesta sessão (mesma limitação já registrada para o edge-agent
  quanto a hardware/rede físicos) — revisitar em ambiente com credenciais
  AWS reais antes do piloto físico.

03/08/2026 device-fleet-service RF01 implementado como POST
  /api/v1/fleet/gateways/{gatewayId}/provision (endpoint não literalmente
  listado nos "principais endpoints" do spec, mesmo precedente de extensão
  usado pelos demais serviços). O gateway precisa já existir no
  camera-management-service (RF01 do spec daquele serviço, POST
  /api/v1/gateways) — este endpoint só valida (GET /api/v1/gateways/{id})
  e obtém o site_id associado de lá, não aceita site_id do chamador,
  evitando duplicar a fonte da verdade da associação gateway/site.
  Idempotente: uma segunda chamada para o mesmo gatewayId não repete o
  registro na AWS (o certificado já foi emitido e a chave privada não pode
  ser reobtida) — retorna o registro existente com alreadyProvisioned=true
  e certificatePem/privateKeyPem nulos.

03/08/2026 device-fleet-service Colunas/tabelas além do "Modelo de dados"
  literal do spec, mesmo precedente de extensão já usado em media-service/
  correlation-enrichment-service/alerting-service: gateways.iot_certificate_arn
  e .offline_alerted_at (o último evita reenviar o alerta de offline a
  cada ciclo de reconciliação enquanto o mesmo episódio persiste — mesmo
  papel de incidents.alerted_at no correlation-enrichment-service).
  model_rollouts.gateway_ids uuid[] do spec foi substituído por uma tabela
  filha rollout_targets (id, rollout_id, gateway_id, status, sent_at,
  confirmed_at, failure_reason) — sem ela não haveria como rastrear
  "confirmou que aplicou" (RNF02) por gateway individualmente, só por
  rollout inteiro. RolloutTargetStatus tem um estado SENT além de
  PENDING/APPLIED/FAILED, distinguindo explicitamente "enviei o comando"
  de "o gateway confirmou que aplicou" — a redação literal de RNF02.

03/08/2026 device-fleet-service RF04 (confirmação de aplicação) exigiu um
  tópico MQTT adicional não listado no spec (sites/{site_id}/gateways/
  {gateway_id}/commands/ack) e uma fila SQS dedicada
  (device-fleet-rollout-ack-inbound, roteada por uma regra do IoT Core
  análoga à de telemetria) — sem um canal de volta o gateway não teria
  como "confirmar que aplicou", exigido explicitamente por RNF02. Contrato
  do ack definido nesta sessão: {rollout_id, gateway_id, status:
  "applied"|"failed", applied_model_version, failure_reason, confirmed_at}.

03/08/2026 device-fleet-service RF02: contrato de telemetria definido
  nesta sessão (specs/01-edge-agent-spec.md não detalha o payload MQTT de
  heartbeat, só o spec de fleet o menciona): {gateway_id, cpu_pct,
  gpu_pct, fps, cameras_connected, timestamp}. "uptime", citado na redação
  de RF02, não tem coluna correspondente no Modelo de dados do spec
  (tabela heartbeats) — não é persistido; revisitar se um dado de uptime
  real for necessário no futuro (exigiria spec update). Telemetria de um
  gateway_id desconhecido (nunca provisionado via RF01) é descartada com
  log, não tratada como falha de infraestrutura — evita reprocessamento
  indefinido da mensagem SQS.

03/08/2026 device-fleet-service RF03 (status agregado) e RF05 (alerta de
  offline): "> 5 min sem heartbeat = suspeito" do spec vira
  sentinel.fleet.heartbeat.delayed-after (default 5m) e o limiar de RF05
  vira sentinel.fleet.heartbeat.offline-after (default 15m, configurável
  como pede RF05), ambos configuráveis via application.yml em vez de
  fixos em código, seguindo o mesmo padrão de configuração usado em
  outros limiares de negócio do projeto (ex.: alert_threshold do
  correlation-enrichment-service). Status calculado sob demanda
  (Gateway.computeStatus) a partir do instante de referência
  (last_heartbeat_at, ou provisioned_at se o gateway nunca reportou) —
  não há um terceiro estado "nunca conectado" distinto de OFFLINE, um
  gateway provisionado mas nunca em contato acaba OFFLINE do mesmo jeito
  depois do limiar, o que é o comportamento correto para efeito de alerta.

03/08/2026 device-fleet-service RF05: alerta publicado na fila
  alerting-inbound no contrato já definido pelo correlation-enrichment-service
  (ver entrada 03/08/2026 daquele serviço acima): {incident_id,
  incident_type, site_id, camera_id, first_event_at, last_event_at,
  event_count, metadata}. incident_type = "device.gateway_offline".
  camera_id é campo obrigatório nesse contrato (IncidentAlertEnvelopeParser
  do alerting-service rejeita mensagem sem ele) mas não se aplica a um
  alerta de gateway — usa-se o UUID nulo (todos zeros) como sentinela de
  "não aplicável". Uma notification_rule (site_id + "device.gateway_offline")
  precisa ser cadastrada manualmente no alerting-service para que o alerta
  de fato vire uma notificação enviada — este serviço não cria a regra
  automaticamente, mesmo comportamento de qualquer outro incident_type
  daquele serviço.

03/08/2026 device-fleet-service Bug encontrado e corrigido durante o teste
  de aceitação: a reconciliação (RF03/RF05) só disparava o alerta de
  offline (RF05) dentro do bloco "status mudou" — mas um gateway nunca
  conectado já nasce com status=OFFLINE (Gateway.provisioned), então, ao
  ultrapassar offline-after sem jamais ter tido um heartbeat, o status
  calculado permanecia OFFLINE (igual ao já persistido) e a "mudança de
  status" nunca era detectada, logo o alerta nunca disparava. Corrigido
  separando a decisão "status mudou" (para persistir) da decisão "precisa
  alertar" (newStatus == OFFLINE && offlineAlertedAt == null), avaliadas
  independentemente em ReconcileGatewayStatusUseCaseImpl.

03/08/2026 device-fleet-service RNF01 (20.000 gateways): RF03 usa uma
  agregação SQL (GROUP BY status) em vez de carregar gateways em memória
  para contar; a reconciliação periódica (RF03/RF05) faz uma única
  consulta indexada (GatewayRepositoryPort#findAll, índices em status e
  last_heartbeat_at) por ciclo — considerado seguro até 20.000 linhas
  pequenas por execução, sem paginação adicional nesta fase (não
  implementado processamento em lote/paralelo, que só se justificaria em
  escala real). RF02 usa o mesmo padrão de poller com virtual threads por
  mensagem já usado em event-ingestion-service/alerting-service.

03/08/2026 device-fleet-service Toda a API exige autenticação. Escritas
  (RF01 provisionamento, RF04 disparo de rollout): ADMIN/OPERADOR, mesmo
  critério dos demais serviços. Leituras (RF03 status/telemetria, RF04
  consulta de rollout): qualquer role autenticada — diferente de
  media-service/correlation-enrichment-service (que restringem leitura
  por role porque os dados envolvem pessoas), aqui o dado é operacional
  (saúde/config de gateway), não pessoal. GatewayValidationClient (RF01)
  chama GET /api/v1/gateways/{id} do camera-management-service — não há
  um endpoint "/validate" dedicado para gateways naquele serviço
  (diferente de câmeras, RF04 daquele spec); 404 é tratado como "gateway
  não existe" (rejeição de negócio), timeout/5xx como
  GatewayValidationUnavailableException (503).

03/08/2026 analytics-api-service Confirmado Spring Boot 4.1.0/Java 25
  reaproveitando as sessões anteriores do mesmo dia. Verificação nova,
  específica desta sessão (primeiro uso de Athena no projeto): API de
  software.amazon.awssdk:athena confirmada via "mvn dependency:get" + javap
  no jar 2.50.3 (não documentação) — StartQueryExecution/GetQueryExecution/
  GetQueryResults com a assinatura esperada, incluindo
  StartQueryExecutionRequest.executionParameters(...) para query
  parametrizada (evita concatenar site_id/datas na query SQL). BOM do AWS
  SDK v2 atualizado de 2.29.0 (fixado originalmente) para 2.50.3 —
  confirmado via maven-metadata.xml do Maven Central (mesma versão já usada
  no device-fleet-service, uma release à frente do 2.50.2 das sessões
  anteriores). jjwt fixado em 0.13.0 (mesma versão dos demais serviços).

03/08/2026 analytics-api-service Achado importante desta sessão: Athena é
  Ultimate-only no LocalStack (confirmado via documentação oficial do
  LocalStack, "Persistence: Not Supported" na Community) — mesma situação já
  registrada para AWS IoT no device-fleet-service. RF05 não pôde ser testado
  contra um LocalStack real; o adapter real (AthenaHistoricalQueryAdapter)
  foi implementado contra a API confirmada acima, e o teste de aceitação
  cobre o contrato do endpoint (start assíncrono + poll) substituindo
  HistoricalEventQueryPort por um fake via @TestConfiguration (mesmo padrão
  do FakeIotConfig do device-fleet-service) — a integração real com
  Athena/S3 não foi exercitada em teste automatizado, ver Bloqueios
  conhecidos.

03/08/2026 analytics-api-service Desvio deliberado da seção "Modelo de
  dados" do spec (mv_daily_incident_counts/mv_camera_uptime como views
  materializadas no schema `analytics`, "atualizadas a partir dos dados de
  correlation e alerting"): isso exigiria acesso direto às tabelas/schemas
  `correlation` e `alerting` de outros serviços, o que viola a regra
  explícita em CLAUDE.md ("Nenhum serviço acessa a tabela de banco de outro
  serviço diretamente") e specs/00-overview.md. Resolução adotada: este
  serviço não tem tabela/schema/JPA próprios nesta sessão — é um gateway de
  agregação somente leitura que consulta correlation-enrichment-service
  (RF06 daquele spec, GET /api/v1/incidents) e alerting-service (RF04
  daquele spec, GET /api/v1/alerts) via REST a cada requisição, sem cache
  /materialização própria. spring-boot-starter-data-jpa, org.postgresql e
  spring.datasource/spring.jpa foram removidos do pom.xml/application.yml
  originais (ficariam sem uso e exigiriam um Postgres vivo só para subir o
  serviço). RNF01 (<1s para os últimos 30 dias) é atendido nesta escala de
  piloto (1 site, 2 câmeras, baixo volume) sem essa camada; se o volume
  crescer, a extensão natural é este serviço consumir os mesmos eventos via
  fila (como os demais serviços já fazem) para popular views materializadas
  em seu próprio schema — não ler o schema alheio diretamente. Isso também
  tornou spring-boot-starter-data-jpa/org.postgresql/flyway desnecessários
  no pom.xml desta sessão (removidos do scaffold original).

03/08/2026 analytics-api-service Como este serviço chama endpoints de
  leitura de outros serviços que também exigem JWT (correlation-enrichment-
  service, alerting-service, media-service — todos exigem autenticação em
  toda a API, RNF02 de cada um), foi introduzido um padrão novo no projeto:
  ForwardAuthorizationInterceptor propaga o header Authorization da
  requisição recebida para as chamadas de saída ("on behalf of" do usuário
  autenticado), em vez de o serviço ter uma identidade própria de sistema.
  Funciona porque os READ_ROLES deste serviço (ADMIN/OPERADOR/VISUALIZADOR)
  são exatamente os mesmos exigidos pelos endpoints de leitura consultados.
  Só funciona synchronous/mesma-thread (RequestContextHolder) — por isso
  RF03 resolve o link de mídia por incidente de forma sequencial, não em
  threads virtuais paralelas manuais (que perderiam o contexto da
  requisição). Aceitável na escala do piloto; revisitar (RNF01) se
  `limit` de incidentes recentes crescer muito.

03/08/2026 analytics-api-service GET /api/v1/incidents do
  correlation-enrichment-service (RF06 daquele spec) não filtra por
  incident_type nem camera_id, só site_id/status/from/to — RF01 (indicadores
  por tipo) e RF02 (série de person.count) filtram/agregam client-side sobre
  as páginas obtidas (IncidentPageLoader, com incidents-page-size=200 e
  max-pages-per-query=50 como salvaguarda contra períodos muito amplos).

03/08/2026 analytics-api-service RF02 (série temporal de pessoas): cada
  ponto vem de um incidente `person.count` do correlation-enrichment-service,
  não de frames brutos — aquele serviço já correlaciona/deduplica leituras
  contínuas em uma janela (RF02/RF03 daquele spec) antes de expor via API, e
  este serviço não acessa a tabela de eventos brutos (regra de dependência).
  Portanto a granularidade da série é limitada pela janela de dedup
  configurada em rule_configs.person.count, não por frame — aceitável no
  piloto (baixo volume); revisitar se um gráfico de fluxo mais granular for
  necessário (exigiria um endpoint novo no correlation-enrichment-service,
  fora do escopo desta sessão).

03/08/2026 analytics-api-service RF03 (link de mídia por incidente): usa o
  último event_id retornado por GET /api/v1/incidents/{id} (eventIds) do
  correlation-enrichment-service — aquele endpoint não tem ORDER BY
  explícito na query de eventos vinculados (achado desta sessão), então é
  "melhor esforço", não uma garantia formal de ordem cronológica. Um
  incidente sem eventos vinculados (não deveria ocorrer na prática) ou sem
  mídia associada (ex.: person.count, que nunca gera evidência — decisão do
  edge-agent) resulta em mediaViewUrl null, assim como qualquer falha de
  comunicação com o media-service (RNF01: não derrubar a listagem por uma
  dependência secundária).

03/08/2026 analytics-api-service RF01 estendido para incluir totalAlerts/
  alertsByStatus além de incidentsByType/incidentsByStatus (a redação
  literal do RF01 só menciona incidentes) — alerting-service está listado
  nas Integrações do spec como fonte de "indicadores gerais", e não havia
  nenhum outro uso para essa integração no spec; sem essa extensão o
  alerting-service não seria consultado em nenhum RF.

03/08/2026 analytics-api-service RF05 implementado com dois endpoints não
  listados nos "principais endpoints" do spec (mesmo precedente de extensão
  já usado pelos demais serviços): POST /api/v1/analytics/historical/query
  (inicia) e GET /api/v1/analytics/historical/query/{queryExecutionId}
  (consulta status/resultado) — RNF01 pede explicitamente tratar a consulta
  histórica como assíncrona/"carregando relatório", o que não cabe em um
  único GET síncrono. A tabela do Glue Data Catalog consultada
  (sentinel.analytics.athena.database/events-table) é assumida já
  provisionada espelhando o envelope padrão de evento
  (specs/00-overview.md), particionada por site_id/data — nenhum serviço
  deste projeto ainda escreve eventos brutos no S3 nesse formato (RF06 do
  event-ingestion-service persiste em Postgres, não S3); o pipeline
  produtor + a tabela Glue são infraestrutura/dado, fora do escopo deste
  serviço, ver Bloqueios conhecidos.

03/08/2026 analytics-api-service Toda a API exige autenticação (RNF02) com
  os mesmos READ_ROLES (ADMIN/OPERADOR/VISUALIZADOR) em todos os endpoints,
  incluindo POST .../historical/query — apesar do método HTTP, RF05 é uma
  consulta (o spec descreve o serviço inteiro como "somente leitura/
  agregação"), não uma escrita de estado próprio.

03/08/2026 audit-compliance-service Reaproveitada a confirmação de Spring
  Boot 4.1.0/Java 25 já feita nas sessões anteriores no mesmo dia (Jackson 3,
  spring-boot-starter-flyway, artefatos Testcontainers renomeados,
  TestRestTemplate movido para spring-boot-resttestclient, jjwt 0.13.0). BOM
  do AWS SDK v2 reconfirmado em 2.50.3 (mesma versão já usada em
  device-fleet-service/analytics-api-service) via maven-metadata.xml do
  Maven Central. Nenhum serviço deste projeto ainda publica na fila SQS
  consumida pelo RF01 nem implementa os endpoints de retenção em lote
  chamados pelo RF03 (ver as duas entradas seguintes) — verificado
  explicitamente no início desta sessão, conforme pedido pelo prompt
  ("confirme quais serviços já emitem eventos de auditoria").

03/08/2026 audit-compliance-service RF01: contrato da fila `audit-inbound`
  definido nesta sessão (nenhum outro serviço publica nela ainda): {
  actor_user_id? (nulo para ações do sistema), action, resource_type,
  resource_id?, details? (objeto livre), occurred_at }. Consumo com o mesmo
  padrão de poller virtual-thread/ack-manual já usado em
  event-ingestion-service/alerting-service. RNF ("nenhum serviço deve falhar
  uma operação porque a auditoria está fora do ar") é atendido pela própria
  natureza fire-and-forget do SQS — um produtor só precisa publicar, nunca
  espera este consumidor.

03/08/2026 audit-compliance-service RF03 ("aciona exclusão no media-service
  e purga de raw_events antigos") não pôde ser implementado contra os
  endpoints reais de media-service/event-ingestion-service porque nenhum dos
  dois expõe uma operação de exclusão em lote por idade (media-service só
  tem DELETE /api/v1/media/{event_id}, um item por vez; event-ingestion-service
  não tem nenhum endpoint de exclusão, só GETs de debug) — e este serviço não
  pode acessar a tabela de outro serviço diretamente (specs/00-overview.md).
  Contrato definido nesta sessão para os dois (RetentionTargetPort,
  MediaRetentionAdapter/RawEventRetentionAdapter): `GET
  /api/v1/{media|events}/retention-inventory` -> {count, oldestOccurredAt}
  (RF04) e `DELETE /api/v1/{media|events}/retention?olderThan=<ISO8601>` ->
  {deleted} (RF03). Nenhum dos quatro endpoints (2 por serviço) existe hoje
  no lado do media-service/event-ingestion-service — ver Bloqueios
  conhecidos. Testado nesta sessão apenas contra stubs HTTP
  (`com.sun.net.httpserver.HttpServer`, mesmo padrão usado no
  analytics-api-service para correlation-enrichment/alerting/media).

03/08/2026 audit-compliance-service As chamadas de RF03 partem de um job
  agendado (RetentionScheduler), sem requisição de usuário para propagar —
  por isso não reaproveita o padrão "on behalf of"
  (ForwardAuthorizationInterceptor) do analytics-api-service, que só
  funciona no contexto síncrono de uma requisição HTTP recebida. Em vez
  disso, `sentinel.integration.{media-service,event-ingestion-service}.token`
  carrega um JWT de sistema (escopo ADMIN) configurado externamente — nenhum
  serviço deste projeto ainda tem um fluxo de client-credentials/conta de
  serviço no auth-service, então por ora esse token precisa ser gerado uma
  vez via login humano e colocado em configuração/secrets manager. Revisitar
  se um fluxo de credenciais de serviço for adicionado ao auth-service.

03/08/2026 audit-compliance-service RF03 modelado com um alvo de retenção
  por `resourceType` (RetentionTargetPort, registrado via
  Map<String,RetentionTargetPort> montado a partir de todos os beans
  Spring que implementam a interface — mesmo padrão do
  Map<NotificationChannel,NotificationSenderPort> do alerting-service). Uma
  política em retention_policies sem adapter registrado para o seu
  resourceType, ou um alvo que responde com erro/timeout
  (RetentionTargetUnavailableException), é pulada com log — não interrompe
  a aplicação da política nos demais tipos de recurso nem derruba o job.
  retention_policies semeada via migration V1 com os dois resourceType do
  piloto (`media`, `raw_event`), 90 dias cada, ajustável via PATCH
  /api/v1/audit/retention-policies/{resourceType} sem redeploy (RF03).

03/08/2026 audit-compliance-service RNF02 ("job de retenção deve ser
  auditável — logar o que foi excluído e quando") implementado fazendo o
  próprio job gravar na trilha que ele ajuda a manter: cada execução por
  resourceType grava um retention_runs (Modelo de dados do spec) E um
  audit_log próprio (action=retention.purge_executed, resource_type,
  details={retentionDays, cutoff, recordsPurged}, actor_user_id=null) — a
  mesma consulta de RF02 (GET /api/v1/audit/log?action=retention.purge_executed)
  já serve como histórico auditável do job, sem mecanismo extra.

03/08/2026 audit-compliance-service Toda a API (/api/v1/audit/**) restrita
  a role ADMIN, incluindo leitura (RF02/RF04) — mais restritivo que o padrão
  ADMIN/OPERADOR/VISUALIZADOR usado para leitura nos demais serviços. Decisão
  deliberada: a trilha de auditoria expõe quem fez o quê em toda a
  plataforma (login, alteração de cadastro, exclusão de mídia) e é o
  artefato usado para demonstrar conformidade
  (specs/10-audit-compliance-service-spec.md, Contexto de negócio) — mais
  sensível que os dados operacionais lidos por OPERADOR/VISUALIZADOR nos
  outros serviços. UserDetailsServiceAutoConfiguration excluída (mesmo
  ajuste dos demais serviços).

03/08/2026 audit-compliance-service AuditLogEntry.details (RF01) e o
  details de retention.purge_executed (RNF02) são persistidos como jsonb via
  @JdbcTypeCode(SqlTypes.JSON) sobre String — mesmo tratamento de
  RawEvent.metadata no event-ingestion-service: passthrough do JSON bruto
  recebido do produtor, sem modelar como Map no domínio (diferente do
  Incident.metadata do correlation-enrichment-service), porque este serviço
  nunca precisa inspecionar campos específicos de `details`, só armazenar e
  devolver via API.

04/08/2026 infra/CI-CD Dockerfile multi-stage criado para os 9 serviços Java
  (maven:3.9-eclipse-temurin-25 no build, eclipse-temurin:25-jre-alpine no
  runtime, usuário não-root, HEALTHCHECK via /actuator/health) e para o
  edge-agent (python:3.11-slim — opencv-python-headless/onnxruntime não têm
  wheel manylinux para musl/Alpine, ver decisão da sessão original do
  edge-agent). Build stage do edge-agent usa o mesmo WORKDIR (/app) que o
  runtime: "uv sync" sem --no-editable instala o pacote local em modo
  editable apontando para um caminho absoluto — se os dois estágios
  tivessem WORKDIR diferente, o import quebraria silenciosamente no
  runtime (reproduzido e corrigido nesta sessão). Todas as imagens buildadas
  e validadas de fato subindo via docker compose antes de fechar a sessão.

04/08/2026 infra/CI-CD Achado importante: a partir de 2026.3.0 a LocalStack
  unificou as imagens Community/Pro num único "LocalStack for AWS" que exige
  LOCALSTACK_AUTH_TOKEN (conta, gratuita ou paga) mesmo para SQS/SNS/S3 —
  confirmado ao reproduzir "License activation failed" com a tag `latest`/
  `2026.07.1`. docker-compose.yml usa `localstack/localstack:4` (última
  série pré-mudança, ainda sem exigir token), mesma tag major já usada pelos
  testes de aceitação (Testcontainers) dos serviços Java — nenhuma mudança
  necessária nesses testes. Revisitar se a série `4.x` parar de receber
  atualizações seguras; nesse caso as opções são criar uma conta LocalStack
  gratuita e configurar o token, ou apontar para uma conta AWS de
  desenvolvimento real.

04/08/2026 infra/CI-CD docker-compose.yml reescrito: os 9 serviços Java
  descomentados, todos configurados via variáveis de ambiente (relaxed
  binding do Spring, ex.: SENTINEL_MESSAGING_SQS_INBOUND_QUEUE_URL) em vez
  de um profile Spring dedicado — cada application.yml já é 100% overridável
  por env var, então um `application-docker.yml` por serviço seria
  duplicação sem necessidade. auth-service ganhou um volume nomeado
  (sentinel_auth_keys:/app/keys) para o par de chaves RSA (RNF02 daquele
  spec) sobreviver a `docker compose restart` — sem isso, cada restart
  invalidaria todos os tokens emitidos e a chave pública já cacheada pelos
  demais serviços. localstack/init-aws.sh (montado em
  /etc/localstack/init/ready.d/) cria as filas SQS e o bucket S3 que os
  serviços esperam encontrar prontos — nenhum serviço cria seus próprios
  recursos em runtime. device-fleet-service (IoT) e analytics-api-service
  (Athena) sobem no compose mas essas integrações específicas não funcionam
  contra LocalStack Community (Pro-only, já registrado nas sessões
  originais desses serviços) — documentado em comentário no compose, não é
  regressão desta sessão.

04/08/2026 infra/CI-CD .github/workflows/ci.yml criado: path-filtering
  (dorny/paths-filter) decide quais dos 9 serviços Java + edge-agent
  recompilar/testar/buildar por push/PR, evitando rebuildar o monorepo
  inteiro a cada commit; workflow_dispatch força rodar tudo (não há diff
  natural pra comparar nesse evento). Testcontainers roda direto no daemon
  Docker do runner ubuntu-latest hospedado pelo GitHub, sem setup adicional.
  mypy do edge-agent roda como `mypy src` (não `mypy .`): rodar contra o
  diretório inteiro expõe 2 erros de tipo preexistentes em
  tests/unit/application/test_process_frame.py, fora do escopo do
  `[tool.mypy] packages=["edge_agent"]` já configurado no pyproject.toml
  (só cobre src/, não tests/) — não corrigidos nesta sessão por serem
  pré-existentes e fora do pedido original (Docker/CI-CD), ver Bloqueios
  conhecidos. Todas as actions fixadas na major mais recente confirmada via
  API do GitHub nesta data (actions/checkout@v7, actions/setup-java@v5,
  dorny/paths-filter@v4, astral-sh/setup-uv@v9, docker/build-push-action@v7,
  docker/setup-buildx-action@v4, actions/upload-artifact@v7) — não assumido
  de conhecimento prévio, várias majors tinham avançado.

04/08/2026 infra/CI-CD .github/workflows/deploy.yml criado como esqueleto
  desabilitado (só workflow_dispatch manual, nunca dispara em push) — a
  infraestrutura AWS (cluster ECS, serviços, repositórios ECR, IAM role de
  OIDC) não existe ainda neste piloto (decisão explícita desta sessão:
  fechar CI agora, deploy real fica para quando a infra for provisionada).
  Autenticação via OIDC (aws-actions/configure-aws-credentials +
  id-token: write), não access key/secret de longa duração. Assume que
  cada ECS service e sua task definition inicial já existem (criados fora
  deste workflow) e sua task definition referencia a tag `:latest` do ECR —
  o job só builda/publica a imagem e chama `aws ecs update-service
  --force-new-deployment`; não versiona task definition como código nesta
  fase (piloto, 1 task por serviço, sem blue/green). Pré-requisitos
  documentados no cabeçalho do arquivo (OIDC provider, IAM role, repos ECR,
  variáveis de repositório/environment `production`).

04/08/2026 infra/CI-CD Repositório GitHub criado nesta sessão
  (github.com/deniscaguilar/sentinel, público) — o projeto não era um repo
  git antes desta sessão. .gitignore raiz criado cobrindo target/ (Java),
  .venv/__pycache__/caches (Python), .idea/, e **/keys/ (chaves RSA/cache de
  chave pública geradas em runtime — nunca devem ser commitadas).

04/08/2026 edge-agent Corrigidos os 2 erros de tipo em
  tests/unit/application/test_process_frame.py encontrados ao configurar o
  mypy no CI (ver entrada anterior de infra/CI-CD) — DetectionEvent.metadata
  é `dict[str, object]` (domain/detection.py), então indexar e comparar com
  `>=` contra um float falha a checagem de tipo. Corrigido com
  `typing.cast(float, ...)` nas duas asserções (duration_seconds,
  stationary_seconds) — o valor real em runtime já era float, só faltava a
  narrativa de tipo para o mypy. `.github/workflows/ci.yml` atualizado de
  `mypy src` para `mypy src tests` (cobertura completa, não só o `[tool.mypy]
  packages=["edge_agent"]` do pyproject.toml) agora que não há mais nada
  bloqueando tests/ no strict mode.

04-05/08/2026 teste-e2e Teste manual de ponta a ponta: stack de nuvem
  completa via docker-compose + edge-agent real (captura de vídeo local via
  cv2.VideoCapture, modelo YOLOX-S ONNX oficial baixado da release do
  Megvii-BaseDetection — primeira vez validado contra um modelo real, ver
  specs/progress.md sessão original do edge-agent) + broker MQTT local
  (mTLS, eclipse-mosquitto) + ponte MQTT→SQS de teste (simula a regra do IoT
  Core). Relatório completo em TESTE-E2E.md (raiz do repo); material de
  apoio reprodutível em e2e-test/. Resultado: 2005 eventos ingeridos (0
  rejeitados), 10 incidentes correlacionados, 8 alertas SENT — pipeline
  event-ingestion→correlation-enrichment→alerting validado de ponta a ponta
  com dados reais pela primeira vez.

04-05/08/2026 teste-e2e Achado (bug real, não corrigido): RF06 do edge-agent
  (upload de evidência) está quebrado contra a implementação real do
  media-service — S3MediaUploader envia {event_id, s3_key, size_bytes,
  content_type} (snake_case) mas UploadUrlRequest/ConfirmUploadRequest do
  media-service esperam {eventId, s3Key, sizeBytes, contentType} (camelCase,
  nenhum serviço configura naming strategy snake_case no Jackson). Toda
  tentativa de upload falha com 400. Reproduzido e confirmado nesta sessão
  (log real do container + bucket S3 do LocalStack vazio após o teste). Ver
  TESTE-E2E.md, achado 1, para detalhes e a correção sugerida (não aplicada).

04-05/08/2026 teste-e2e Achado (bug real, não corrigido): RF08 do edge-agent
  (telemetria de saúde) está quebrado contra RF02 do device-fleet-service —
  MqttHealthReporter publica em gateways/{gateway_id}/health com payload
  {gateway_id, reported_at, cpu_percent, gpu_percent, inference_fps,
  cameras}, mas TelemetryEnvelopeParser espera o tópico
  sites/{site_id}/gateways/{gateway_id}/telemetry com payload {gateway_id,
  cpu_pct, gpu_pct, fps, cameras_connected, timestamp} — nem tópico nem
  campos batem. Reproduzido nesta sessão (device-fleet-service loga
  IllegalArgumentException "campo obrigatório ausente na telemetria:
  timestamp" e a mensagem fica reprocessando indefinidamente na fila). Ver
  TESTE-E2E.md, achado 2.

04-05/08/2026 teste-e2e Achado (bug menor, não corrigido): GET
  /api/v1/analytics/summary e /people-flow sem os query params obrigatórios
  from/to retornam 403 (corpo vazio, headers de security do Spring) em vez
  de 400 — a causa real (MissingServletRequestParameterException) é
  resolvida corretamente pelo DefaultHandlerExceptionResolver, mas o status
  que chega ao cliente é 403, provavelmente por como a Security Filter Chain
  intercepta o forward interno pro /error. Confuso para quem consome a API
  (parece erro de permissão). Ver TESTE-E2E.md, achado 4.

04-05/08/2026 infra/CI-CD Bug de orquestração encontrado e corrigido:
  docker-compose.yml (criado na sessão anterior) não tinha depends_on
  explícito no auth-service para alerting-service/
  correlation-enrichment-service/media-service/analytics-api-service — em um
  `docker compose up` do zero isso é uma corrida (esses serviços podem subir
  antes do auth-service responder, falhar a busca da chave pública uma
  única vez, e ficar devolvendo 403 pra tudo indefinidamente, sem retry
  periódico bem-sucedido). Reproduzido nesta sessão e corrigido adicionando
  `auth-service: condition: service_healthy` explícito nos quatro serviços.

05/08/2026 edge-agent Corrigido o achado 1 do TESTE-E2E.md: S3MediaUploader
  enviava {event_id, s3_key, size_bytes, content_type} (snake_case) para o
  media-service, que espera camelCase (eventId, s3Key, sizeBytes,
  contentType) — todo upload de evidência falhava com 400. Ajustados os
  nomes de campo no request e na leitura da resposta (uploadUrl/s3Key, já
  eram camelCase). Teste de regressão novo:
  tests/integration/storage/test_s3_media_uploader.py (mocka requests, sem
  rede real). Revalidado ao vivo: bucket sentinel-media-piloto do LocalStack
  recebeu arquivos reais após rodar o edge-agent de novo contra o mesmo
  vídeo (9 uploads confirmados).

05/08/2026 edge-agent Corrigido o achado 2 do TESTE-E2E.md: MqttHealthReporter
  publicava em gateways/{gateway_id}/health com payload
  {gateway_id, reported_at, cpu_percent, gpu_percent, inference_fps,
  cameras} — não batia nem no tópico nem nos nomes de campo com o que
  TelemetryEnvelopeParser (device-fleet-service) espera. Corrigido: agora
  publica em sites/{site_id}/gateways/{gateway_id}/telemetry com
  {gateway_id, cpu_pct, gpu_pct, fps, cameras_connected, timestamp}
  (timestamp formatado terminando em "Z" — java.time.Instant.parse não
  aceita o "+00:00" que datetime.isoformat() produz por padrão para UTC).
  MqttHealthReporter passou a receber site_id no construtor; main.py
  atualizado. Teste de regressão novo:
  tests/integration/messaging/test_mqtt_health_reporter.py. Revalidado ao
  vivo: device-fleet-service passou a processar a mensagem com sucesso até
  a regra de negócio (antes: IllegalArgumentException de campo ausente;
  depois: "Telemetria recebida de gateway não provisionado — descartada",
  comportamento correto já que o gateway de teste nunca foi provisionado de
  fato, limitação do LocalStack Community com IoT, já conhecida).

05/08/2026 analytics-api-service Corrigido o achado 4 do TESTE-E2E.md:
  GET /api/v1/analytics/summary e /people-flow sem os query params
  obrigatórios from/to retornavam 403 em vez de 400 — o forward interno do
  container para /error (usado pelo DefaultHandlerExceptionResolver ao
  resolver MissingServletRequestParameterException) caía em
  anyRequest().authenticated() da SecurityConfig e a Security Filter Chain
  sobrescrevia o status correto por 403. Corrigido adicionando "/error" a
  PUBLIC_ENDPOINTS. mvn test: 18/18 continuam passando (sem regressão).
  Revalidado ao vivo: sem from/to agora retorna 400 com corpo
  RFC-7807-like; com os parâmetros corretos continua 200; sem
  Authorization continua corretamente 403 (não abriu a segurança).

05/08/2026 edge-agent Providers do ONNX Runtime tornados configuráveis
  (RNF01, Jetson Orin Nano) — YoloxOnnxDetector aceita `providers: list[str]`
  (novo parâmetro), filtrado contra `ort.get_available_providers()`:
  providers pedidos mas indisponíveis são ignorados com log de aviso; se
  nenhum dos pedidos estiver disponível, levanta
  `OnnxProviderUnavailableError` (falha explícita, não mascarada rodando
  num provider diferente do configurado). Novo campo `model_providers` em
  GatewayConfig, default `["CPUExecutionProvider"]` (preserva o
  comportamento anterior). Motivação: contra uma câmera ao vivo (diferente
  do vídeo de teste, que só é lido no ritmo do processamento), inferência
  mais lenta que o FPS real da câmera atrasa o processamento
  continuamente. Não validado contra GPU/TensorRT real — o onnxruntime do
  PyPI usado no projeto é CPU-only; no Jetson real, o build fornecido pelo
  JetPack da NVIDIA inclui TensorRT/CUDA, fora do alcance desta sessão sem
  o hardware. Testes novos:
  tests/unit/infrastructure/inference/test_yolox_detector.py.

05/08/2026 edge-agent Renovação automática do token do media-service
  (RF06) — achado na sessão de teste E2E anterior (nota operacional 6:
  access token de 15min não sobrevive a um gateway de vida indefinida).
  Novo adapter RefreshingTokenProvider
  (infrastructure/auth/refreshing_token_provider.py): guarda um refresh
  token (obtido uma vez, login humano de conta de serviço — auth-service
  não tem fluxo de client-credentials, ver bloqueio já registrado na sessão
  do audit-compliance-service) e chama POST /api/v1/auth/refresh
  (auth-service, já existente, nenhuma mudança no lado Java) pouco antes do
  access token expirar. Refresh do auth-service é rotativo (revoga o token
  antigo a cada uso) — o token rotacionado é persistido em
  storage.auth_refresh_token_path (novo campo, arquivo com permissão 0600)
  para sobreviver a um restart do edge-agent sem tentar reusar um refresh
  token já revogado. MediaServiceConfig trocou `auth_token` por
  `auth_service_url` + `auth_refresh_token`; S3MediaUploader passou a
  receber um TokenProvider em vez de string estática. Testes novos:
  tests/integration/auth/test_refreshing_token_provider.py (6 casos).

05/08/2026 infra/CI-CD Primeira IaC deste repositório:
  infra/terraform/iot-rules/ — duas aws_iot_topic_rule (sites/+/events ->
  event-ingestion-inbound, sites/+/gateways/+/telemetry ->
  device-fleet-telemetry-inbound, tópicos confirmados no
  TESTE-E2E.md/achado 2) + IAM role/policy que o IoT Core assume para
  publicar nas duas filas via sqs:SendMessage. Assume que as filas SQS já
  existem (data "aws_sqs_queue" por nome) — mesma fase de piloto de
  deploy.yml (infra provisionada fora do Terraform por ora). Provider AWS
  ~> 6.58 (confirmado via registry.terraform.io antes de fixar a versão).
  terraform fmt/init/validate rodados localmente e limpos; terraform plan
  chega a autenticar contra a AWS real (InvalidClientTokenId com
  credenciais fake, confirma configuração semanticamente válida) — não
  aplicado contra conta AWS real nesta sessão.

06/08/2026 infra/terraform Infraestrutura AWS completa do piloto:
  infra/terraform/platform/ (novo, 68 declarações de resource/data) —
  VPC (2 AZs, 1 NAT Gateway — RNF do piloto não exige HA), ECS Fargate
  (cluster + Service Connect + 9 task definitions/services), ALB público
  roteado por path (replica exatamente os @RequestMapping de cada
  Controller, conferido antes de escrever — sem host-based routing/HTTPS
  por não haver domínio próprio ainda), RDS Postgres único (schema por
  serviço, manage_master_user_password nativo — sem senha em texto puro no
  state), S3 (media/athena-results/events-raw), SQS (as 8 filas), IAM
  (execution role compartilhada + task role por serviço com permissão
  mínima conferida contra o código real de cada serviço), EFS (chaves RSA
  do auth-service, RNF02), Glue Catalog (RF05 do analytics-api-service).
  infra/terraform/iot-rules/ (criado na sessão anterior) consolidado para
  dentro deste módulo (iot.tf) e removido como diretório separado — as
  regras agora referenciam as filas SQS deste mesmo state diretamente, em
  vez de um data source por nome; dois state files gerenciando os mesmos
  recursos AWS teria causado conflito. infra/terraform/bootstrap/ (novo)
  cria o bucket S3 de state remoto — locking nativo do backend s3
  (use_lockfile, estável desde Terraform 1.11) em vez de DynamoDB
  (confirmado deprecated desde essa versão, achado desta sessão que evitou
  criar uma tabela desnecessária).

06/08/2026 infra/terraform Dois achados por verificação direta (não
  assumidos): (1) descrições de security group da AWS só aceitam ASCII —
  `terraform validate` rejeitou "ALB público" com "doesn't comply with
  restrictions"; todas as descrições de SG/regra neste módulo estão em
  inglês/ASCII por causa disso (comentários HCL continuam em português).
  (2) o usuário "sentinel" criado no Dockerfile do auth-service via Alpine
  `adduser -S` NÃO tem uid/gid 1000 como seria comum assumir — confirmado
  rodando `docker run --entrypoint id` na imagem real: uid=100, gid=101.
  O access point do EFS (auth-keys) usa esses valores reais, não 1000.

06/08/2026 infra/terraform Decisão de design: image_tag da task definition
  fixo em "latest" (var.image_tag), não recalculado a cada deploy de
  código — terraform apply so garante que a INFRAESTRUTURA existe/esta
  correta (idempotente, seguro rodar sempre); o deploy de codigo continua
  sendo o mesmo mecanismo leve ja existente (docker build/push + aws ecs
  update-service --force-new-deployment). Resolve de forma natural o pedido
  de "validar se deve provisionar ou so seguir com o deploy": nao existe
  logica condicional separada, terraform apply e sempre idempotente e
  sempre roda primeiro.

06/08/2026 infra/CI-CD .github/workflows/deploy.yml reescrito: job
  terraform-apply (novo, roda antes do build/push) aplica
  infra/terraform/platform de verdade a cada execucao, via OIDC + backend
  S3 configurado com -backend-config (bucket vem de
  vars.TF_STATE_BUCKET, output do bootstrap). ECR repository URL e nome do
  cluster ECS passam a vir de terraform output em vez de variaveis de
  repositorio configuradas a mao (vars.ECR_REGISTRY/ECS_CLUSTER_NAME
  removidas). Pre-requisito de IAM da role de deploy ficou bem mais amplo
  (precisa poder criar VPC/RDS/ECS/IAM/ALB/EFS/etc, nao so ECR/ECS) —
  documentado no cabecalho do arquivo, nao aplicavel nesta sessao (sem
  conta AWS). .github/workflows/ci.yml ganhou o job terraform-validate
  (fmt + init -backend=false + validate, path-filtering por
  infra/terraform/{bootstrap,platform}) — mesmo nivel de checagem que os
  outros jobs de CI, roda sem credenciais AWS reais.

06/08/2026 infra/CI-CD Esclarecimento de modelo (pergunta direta do
  usuario, decisao confirmada: manter como esta): merge na main NAO
  deploya nada — deploy.yml so tem workflow_dispatch, sem "on: push". O
  deploy de imagem/codigo ja e por servico (input `service`, um por vez).
  O `terraform apply`, porem, NAO e por servico — os 9 servicos vivem no
  mesmo state (infra/terraform/platform), entao todo deploy reconcilia a
  infra dos 9 juntos (idempotente, seguro, mas nao escopado). Avaliadas e
  descartadas por ora: deploy automatico no merge (path-filtering como o
  ci.yml ja faz) e state Terraform separado por servico (isolamento maior,
  mas precisaria de um module base + remote state entre modulos para
  recursos hoje compartilhados como VPC/RDS/ALB). Revisitar se o piloto
  crescer para mais de um desenvolvedor ou exigir deploys mais frequentes
  e independentes por servico.

06/08/2026 infra/CI-CD Revertida a decisao da entrada anterior no mesmo dia
  ("deploy automatico no merge... avaliadas e descartadas por ora") — pedido
  explicito do usuario logo em seguida para ligar deploy automatico no push
  para a main. deploy.yml ganhou `on.push` (branches main, paths
  services/** e infra/terraform/platform/**) alem do workflow_dispatch ja
  existente. Novo job `changes` (mesma tecnica de path-filtering do
  ci.yml) decide quais dos 9 servicos buildar/implantar: no push, so os que
  mudaram (services/<nome>/**); no workflow_dispatch, so o escolhido, ou
  todos os 9 se `service: all` (opcao nova no input, pensada para o
  bootstrap inicial — rodar uma vez manualmente para popular os 9
  repositorios ECR antes de depender de pushes incrementais, que so
  builda o que mudou desde o commit anterior). Um push que so mexe em
  infra/terraform/platform/ (sem tocar nenhum services/**) roda o
  terraform apply mas nao builda nenhuma imagem — job build-and-deploy
  pulado quando a lista de servicos fica vazia. terraform-apply agora
  expoe ecr_repository_urls inteiro (JSON, nao mais uma unica URL) porque
  o job build-and-deploy virou uma matrix (pode implantar varios servicos
  no mesmo run).

06/08/2026 infra/terraform PRIMEIRA INFRAESTRUTURA REAL NA CONTA AWS DO
  USUARIO (conta 161007500458, us-east-1) — conta pessoal criada nesta
  sessao especificamente para o piloto. infra/terraform/bootstrap aplicado
  de verdade: bucket S3 sentinel-tfstate-161007500458 (versionado,
  criptografado, acesso publico bloqueado) guardando o state remoto dos
  demais modulos. Achado durante o apply: o usuario IAM criado pelo usuario
  (denis-admin) inicialmente nao tinha nenhuma permissao efetiva —
  AdministratorAccess tinha sido anexado a um GRUPO (`administrators`), nao
  diretamente ao usuario; `iam:List*` tambem falhava por AccessDenied ate
  confirmarmos a membership no grupo via `aws iam list-groups-for-user`.
  Nenhum bug de configuracao nossa, so uma confusao comum de console AWS.

06/08/2026 infra/terraform Novo modulo infra/terraform/github-oidc/ (nao
  estava no escopo original da sessao anterior) — cria o IAM OIDC provider
  (token.actions.githubusercontent.com) e a role sentinel-gha-deploy que
  .github/workflows/deploy.yml assume. Tambem aplicado de verdade.
  Achado/decisao: `thumbprint_list` do aws_iam_openid_connect_provider e
  tecnicamente ignorado pela AWS para o provider do GitHub (a AWS valida
  contra sua propria lista de CAs confiaveis, nao o thumbprint informado —
  confirmado antes de escrever, nao assumido) mas o argumento continua
  obrigatorio no schema do Terraform; usado o thumbprint real do
  certificado da GitHub (6938fd4d98bab03faadb97b34396831e3780aea1), nao um
  placeholder. A role sentinel-gha-deploy ja existia (criada manualmente
  pelo usuario seguindo instrucoes de console desta mesma conversa, antes
  da decisao de tratar isso como Terraform) com a MESMA trust policy e
  MESMA policy AdministratorAccess que o modulo criaria — importada para o
  state via `terraform import` em vez de recriada (aws_iam_role.deploy e
  aws_iam_role_policy_attachment.deploy_admin), terraform plan final deu
  "No changes" confirmando que bate exatamente.

06/08/2026 infra/CI-CD Environment "production" e as 3 variaveis
  (AWS_REGION, AWS_DEPLOY_ROLE_ARN, TF_STATE_BUCKET) configuradas de
  verdade no repositorio GitHub via `gh api`/`gh variable set` (o
  environment nao existia ainda — precisou ser criado antes, `gh variable
  set --env production` falha com 404 num environment inexistente).
  deploy.yml esta pronto para rodar de verdade no proximo push/dispatch —
  infra/terraform/platform (o modulo grande: VPC/ECS/RDS/ALB/S3/SQS/etc,
  com custo real de NAT Gateway/ALB/RDS) ainda NAO foi aplicado nesta
  sessao — só bootstrap e github-oidc, que sao de custo desprezivel
  (nenhum recurso com cobranca por hora).

06/08/2026 infra/terraform Estimativa de custo do modulo platform
  apresentada ao usuario antes de aplicar de verdade: NAT Gateway (~$33/mes)
  e ALB (~$16-20/mes) nunca sao cobertos pelo Free Tier; ECS Fargate (9
  servicos 24/7, ~$80-85/mes) tambem nao — e o maior custo. RDS
  db.t4g.micro e o unico item realmente coberto (750h/mes gratis nos
  primeiros 12 meses de conta). Total 24/7 estimado: ~$130-145/mes.
  Decisao: aplicar so para testar e derrubar em seguida
  (infra/terraform/platform/apply.sh + destroy.sh, novos), nao deixar
  rodando continuamente. destroy.sh desabilita deletion_protection do RDS
  via AWS CLI antes do terraform destroy (senao o destroy falha - RDS nao
  deixa apagar instancia com essa protecao ligada). s3.tf ganhou
  force_destroy=true e ecr.tf ganhou force_delete=true nos 3
  buckets/9 repositorios (sem isso, destroy falha com
  BucketNotEmpty/RepositoryNotEmpty assim que houver qualquer objeto/imagem
  real de um teste anterior). infra/terraform/platform ainda NAO foi
  aplicado contra a conta AWS real nesta sessao (só os scripts foram
  criados, por pedido explicito do usuario — "sem rodar agora que temos
  mais trabalho para fazer ainda antes de testar em ambiente AWS").

06/08/2026 auth-service/camera-management-service Multi-tenant "leve"
  implementado antes da spec do dashboard, por decisao explicita do usuario
  ("vamos com a versao leve de multi-tenant agora, antes da spec") — pilar
  necessario para o dashboard mostrar dados isolados por cliente mesmo com
  o piloto atual sendo um unico tenant. Escopo decidido (Opcao B de duas
  propostas):
  - auth-service: nova tabela `auth.tenants` (id, name, created_at) SEM fk
    a partir de `auth.users.tenant_id` (NOT NULL) — deliberado: nao ha CRUD
    de tenant nesta fase (so bootstrap manual via SQL, igual ao primeiro
    admin), entao uma FK so obrigaria seed de tenant em todo teste de
    persistencia sem trazer beneficio real. JWT ganhou claim `tenant_id`.
    `POST/GET /api/v1/users` e `PATCH /api/v1/users/{id}/role` agora operam
    só sobre usuarios do tenant do chamador (extraido do JWT via novo
    `AuthenticatedUser`, nunca aceito do cliente).
  - camera-management-service: `tenant_id` (NOT NULL, sem FK — nenhum
    servico acessa tabela de outro) adicionado em `sites`, e denormalizado
    em `cameras`/`gateways` (copiado do site na criacao, evita join a cada
    leitura). `POST /api/v1/sites` atribui o tenant do criador;
    `POST /api/v1/cameras` e `POST /api/v1/gateways` verificam que o
    `site_id` (e cameras, no caso do gateway) pertence ao mesmo tenant,
    senao 404 (mesmo comportamento de recurso inexistente, evita vazar
    existencia cross-tenant).
  - Decisao deliberada de NAO tocar: leituras (`GET`) continuam publicas e
    sem filtro de tenant, e updates (`PUT`/`PATCH`) nao verificam tenant do
    registro afetado. Motivo: `GET /api/v1/cameras/{id}/validate`
    (event-ingestion-service) e `GET /api/v1/gateways/{id}`
    (device-fleet-service) sao chamados hoje sem JWT — exigir autenticacao
    nessas leituras quebraria os dois fluxos. Como todo o resto de leitura
    ja e publico, adicionar tenant check só em updates seria seguranca
    parcial sem isolamento real. Isolamento de exibicao por tenant fica
    para a camada de agregacao (dashboard/analytics-api-service), que filtra
    usando o `tenantId` agora presente em `SiteResponse`/`CameraResponse`/
    `GatewayResponse`.
  - `UserResponse` tambem ganhou `tenantId`. Email continua globalmente
    unico entre tenants (login por email sem tenant no request).
  - Testes atualizados para os novos campos obrigatorios; 2 testes novos por
    servico cobrindo rejeicao cross-tenant (`ChangeUserRoleUseCaseImplTest`,
    `CreateCameraUseCaseImplTest`, `CreateGatewayUseCaseImplTest`). Suites
    completas green: auth-service 46/46, camera-management-service 22/22.
  - Pendente para a sessao da spec do dashboard: endpoint tipo `/me` no
    auth-service (hoje nao existe forma de o front descobrir o nome do
    proprio tenant, só o id via claim do JWT).

06/08/2026 dashboard Spec `11-dashboard-spec.md` escrita (Next.js + TypeScript,
  App Router). Decisoes principais: Server Components/Server Actions chamando
  os backends direto via ECS Service Connect (sem proxy HTTP generico); JWT em
  cookies httpOnly, nunca exposto a JS no browser (sem CORS como efeito
  colateral, tudo roda server-side ou mesmo-origin); guard
  `assertSiteBelongsToTenant`/`assertGatewayBelongsToTenant` dentro do proprio
  dashboard (nao nos 5 servicos que ainda nao conhecem `tenant_id`) para nao
  reabrir servicos ja testados so por causa do dashboard. Endpoint `/me` no
  auth-service (cogitado na sessao anterior) descartado por ora — JWT ja carrega
  email/role/tenant_id, suficiente pro escopo atual (sem seletor de tenant no
  piloto).

  Revisao da spec identificou 3 gaps reais de backend, fechados na mesma sessao
  (nao apenas documentados) para o frontend poder ser implementado sem bloqueio:
  - `correlation-enrichment-service`: `GET /api/v1/rules` (novo
    `ListRuleConfigsUseCase`) retorna a visao efetiva dos 6 `event_type`
    conhecidos, aplicando `RuleConfig.defaults()` para qualquer tipo sem linha
    em `rule_configs` — mesmo fallback que `ProcessValidatedEventUseCaseImpl`
    já usa em runtime, só que agora exposto via API. `SecurityConfig` ganhou
    `GET /api/v1/rules/**` em `READ_ROLES`. Antes só existia `PATCH` (regra
    "as cegas", sem visibilidade do estado atual). 21/21 testes passando.
  - `alerting-service`: `GET /api/v1/notification-rules?site_id=` (novo
    `ListNotificationRulesUseCase` + `NotificationRuleRepositoryPort.findBySiteId`)
    lista os destinatarios ja cadastrados por site. Antes só existia `POST`
    (mesmo problema de "as cegas"). Sem `PUT`/`DELETE` ainda — só listar e
    adicionar, fora de escopo por ora (ver `11-dashboard-spec.md`). 11/11
    testes passando.
  - `device-fleet-service`: achado mais serio que os dois acima — `GET
    /api/v1/fleet/status` nao aceitava NENHUM filtro, so agregava a frota
    inteira (`GatewayRepositoryPort.countByStatus()` sem parametro). Sem
    isso, a tela de Fleet health do dashboard misturaria gateways de outros
    tenants assim que existisse mais de um — nao e so "falta de listagem"
    como os outros 2 gaps, e sim ausência de qualquer forma de escopar a
    consulta. Corrigido adicionando `site_id` opcional (nulo = todos os
    sites, comportamento antigo preservado) em
    `GetFleetStatusUseCase.getFleetStatus(UUID)`,
    `GatewayRepositoryPort.countByStatus(UUID)` e na query JPQL
    (`GatewayJpaRepository`). Unica mudanca de assinatura dos 3 gaps (as
    outras 2 foram só endpoints novos) — sem risco porque o unico caller era
    o proprio `FleetController`, sem consumidor externo. 24/24 testes
    passando (2 novos: `GetFleetStatusUseCaseImplTest`).

  Os 3 gaps foram fechados sem quebrar nenhum contrato consumido por outro
  serviço (`event-ingestion-service`, `device-fleet-service`'s próprios
  clientes de `/gateways/{id}` etc. continuam intactos) — só endpoints novos
  ou parâmetros opcionais com default equivalente ao comportamento anterior.

06/08/2026 dashboard Implementação completa a partir de `11-dashboard-spec.md`,
  na mesma sessão em que a spec foi escrita. Primeira sessão de um serviço
  não-Java — stack confirmada via `npm view` (não por busca textual): Next.js
  16.3.0, React 19.2.8, TypeScript 5.9.3 (não a 7.0 mais nova — ainda sem API
  programática estável, quebraria `eslint-config-next`/`typescript-eslint`),
  Tailwind 4.3.3, Node 24 (LTS ativa; Node 26 só vira LTS em outubro/2026).
  `services/dashboard/`, não `dashboard/` na raiz (mesmo padrão dos outros 9).

  Achado importante do Next.js 16 (não documentado na spec, só descoberto ao
  implementar): `middleware.ts` foi renomeado para `proxy.ts` (função
  exportada também muda de `middleware` para `proxy`) — um `middleware.ts`
  esquecido é **ignorado silenciosamente no build, sem warning**, e todas as
  rotas ficariam desprotegidas sem nenhum sinal de erro. Usado para reforçar
  isso no próprio spec (seção "Sessão e autenticação"), já que é exatamente o
  tipo de armadilha de versão que `CLAUDE.md` pede pra checar.

  Desenho de sessão implementado (mais preciso que a primeira versão da spec,
  que descrevia só refresh reativo): `src/proxy.ts` decodifica o `exp` de
  `sentinel_at` a cada request e renova **proativamente** via
  `POST /api/v1/auth/refresh` antes da página renderizar (`cookies().set()`
  só é permitido em Server Action/Route Handler/proxy — nunca durante o
  render de um Server Component, por isso não dava pra fazer só refresh
  reativo do jeito que a spec original sugeria). `lib/api/http.ts` mantém um
  refresh reativo como rede de segurança para 401 que escapem do proxy.

  Variáveis de ambiente dos serviços de backend: `AUTH_SERVICE_URL`,
  `CAMERA_MANAGEMENT_SERVICE_URL` etc., sem prefixo `SENTINEL_`/relaxed
  binding (isso é convenção do Spring; Next.js lê `process.env` direto) —
  ajustado na spec, que original mente sugeria o padrão Java por engano.
  `COOKIE_SECURE=false` setado só no `docker-compose.yml` local (sem TLS);
  produção mantém o default `true` (RNF02).

  Testado via curl com cookies reais (sem ferramenta de browser disponível
  nesta sessão) contra o stack completo depois de recriar o volume do
  Postgres (a migration `V2__add_tenants.sql` de 06/08/2026 quebrou com dados
  antigos no volume — mesmo aviso que já estava no comentário da própria
  migration): bootstrap de tenant+admin, criação de site/câmera/gateway via
  API, login real no auth-service, e as 9 páginas protegidas devolveram 200
  com dados reais (nome do site, câmera, as 6 regras de correlação, o
  gateway). Confirmado também: proxy redireciona pra /login sem sessão;
  com access token inválido mas refresh válido, renova e reescreve os 2
  cookies automaticamente (visto via `Set-Cookie` na resposta); com os dois
  inválidos, redireciona e limpa os cookies. Export CSV via Route Handler
  funcional. Consulta histórica falha com 502 tratado (Athena não existe no
  LocalStack Community, gap já documentado desde a sessão do
  analytics-api-service) — comportamento esperado, não é bug novo.

  Não testado nesta sessão: interatividade client-side de verdade (clique de
  mouse, JS rodando no browser) — exigiria um browser real ou ferramenta de
  automação, nenhum disponível. Mutações via Server Action ficaram só
  "validadas por revisão de código" no fechamento inicial — fechado na
  revisão de 07/08/2026 (ver entrada seguinte).
```

07/08/2026 dashboard Revisão de ponta a ponta pedida explicitamente pelo
  usuário ("revisa tudo... para fecharmos todos os fluxos e cenários") antes
  de derrubar a stack. Fechou a lacuna mais importante deixada na sessão
  anterior: mutações via Server Action não tinham sido exercitadas ao vivo.

  Descoberto como reproduzir o protocolo de progressive-enhancement do React
  Server Actions via curl puro (sem JS): a página renderiza
  `<input type="hidden" name="$ACTION_ID_<hash>">` para actions sem argumento
  bound, ou `$ACTION_REF_N` + `$ACTION_N:0` (referência ao id da action) +
  `$ACTION_N:1` (array com os argumentos bound) para actions com `.bind()`.
  Bastou extrair esses campos do HTML já autenticado e reenviar como
  `multipart/form-data` pro mesmo path. Com isso, testado ao vivo (todos com
  sucesso, dado real verificado direto no banco/API do serviço-alvo depois):
  - Login real via `loginAction`/`useActionState` (sucesso: 303 + 2 cookies
    setados; credencial errada: 200 com a mensagem de erro inline, sem
    redirect) e logout (`logoutAction`: 303 + cookies limpos + refresh token
    efetivamente revogado no auth-service, confirmado tentando reusar).
  - `createSiteAction`, `createCameraAction`, `createGatewayAction` (esse
    último com o padrão de checkbox multi-valor via `formData.getAll`),
    `createUserAction`, `updateCameraStatusAction` (bound action),
    `updateRuleConfigAction` (bound action com campos numéricos),
    `createNotificationRuleAction` (split de string por vírgula) — todos
    persistiram corretamente no serviço de backend correspondente.
  - Isolamento por tenant confirmado outra vez sob mutação: `createSiteAction`
    atribuiu o `tenant_id` do admin logado automaticamente, sem o cliente
    poder escolher.
  - Gating de role: criado um segundo usuário (`VISUALIZADOR`) e logado como
    ele — `/admin/users` e `/admin/audit` mostraram "Acesso restrito",
    `/admin/sites` mostrou os dados mas sem os formulários de criar/editar,
    `/alerts` sem botão "Reconhecer". Confirmado que isso não é só estética:
    uma tentativa direta de `POST /api/v1/sites` no camera-management-service
    com o token do VISUALIZADOR (contornando a UI) voltou 403 — a UI escondida
    é conveniência, o backend é a fronteira real (RNF04 da spec).

  Achado de revisão de código (não de teste ao vivo): `fleet/[id]/page.tsx`
  deixava `ForbiddenTenantError` (lançado por `assertGatewayBelongsToTenant`
  quando o `id` da URL é de um gateway de outro tenant) propagar sem tratamento
  — cairia na página de erro genérica do Next.js em vez do 404 limpo que
  `cameras/[id]` e `incidents/[id]` já davam pro mesmo tipo de acesso negado.
  Corrigido com `.catch()` convertendo pra `notFound()`. Sem risco de
  segurança de qualquer forma (o acesso já era negado antes da correção, só a
  página de erro mudou), mas inconsistente — corrigido por consistência.

  Fechado também o que tinha ficado só documentado como TODO na spec:
  `dashboard` adicionado a `.github/workflows/ci.yml` (novo filtro de path,
  job `test-dashboard` com `npm ci`/`lint`/`build`, incluído na matriz do
  `docker-build` existente) — `next build` já cobre type-check completo, e o
  serviço não tem suíte de testes automatizados própria ainda (validado
  manualmente nesta sessão, ver acima). `deploy.yml` **não** foi mexido de
  propósito — ainda não existe ECR/task definition/service ECS pro dashboard
  em `infra/terraform/platform`, então adicionar lá agora quebraria o
  workflow na primeira execução; fica pra quando essa infra for escrita (ver
  seção "Deploy" de `11-dashboard-spec.md`).

  Também criado `services/dashboard/.env.example` (documentando as URLs
  `localhost:808X` pra rodar `npm run dev` fora de container contra um stack
  já de pé) e reescrito `services/dashboard/README.md` (o `create-next-app`
  deixa um genérico apontando pra Vercel, sem nada específico do projeto).
  `README.md` da raiz atualizado (estrutura do repo, ordem de implementação,
  stack, nota de que `deploy.yml` ainda não cobre o dashboard).

  Stack derrubada ao final (`docker compose down -v`) a pedido do usuário —
  nada rodando, sem containers/volumes órfãos. Suites Java das 5 sessões
  anteriores (auth, camera-management, correlation-enrichment, alerting,
  device-fleet) rodadas mais uma vez por precaução: 124/124 testes passando,
  nada regrediu com o trabalho desta sessão (que só tocou o dashboard e os
  2 workflows de CI/CD).

07/08/2026 dashboard/infra Infraestrutura Terraform do dashboard escrita
  (`infra/terraform/platform/dashboard.tf`) e `deploy.yml` atualizado pra
  implantar de verdade — a pedido explícito do usuário, na mesma sessão em
  que perguntou "como fica o edge [-agent] pra saber de qual câmera está
  enviando" (resposta abaixo).

  Decisão de desenho: dashboard NÃO entrou nos `for_each = toset(local.service_names)`
  genéricos usados pelos 9 serviços Java em `ecr.tf`/`ecs_services.tf`/`alb.tf`/
  `iam.tf` — forma diferente o bastante (rota ALB `/*` catch-all em vez de
  paths específicos, health check `/api/health` em vez de `/actuator/health`,
  sem banco/EFS/fila, variáveis de ambiente são URLs de outros serviços) que
  forçar no mesmo loop exigiria condicional em quase todo lugar. Arquivo à
  parte (`dashboard.tf`) reaproveitando VPC/ALB/cluster/security groups já
  existentes: ECR repo próprio, task role vazia (dashboard não chama nenhuma
  API da AWS — só HTTP pros outros 8 serviços), task definition, target
  group, ECS service. `outputs.tf` (`ecr_repository_urls`) ganhou um `merge()`
  incluindo o repo do dashboard, pra `deploy.yml` continuar genérico.

  Achado que exigiu atenção: a prioridade das regras do ALB
  (`aws_lb_listener_rule`) é hoje calculada por `idx+1` sobre a iteração de
  `local.service_meta` (um map — Terraform itera map em ordem alfabética de
  chave, não ordem de inserção). Se "dashboard" entrasse nesse mesmo mapa com
  path `/*`, ele ficaria intercalado alfabeticamente entre
  "correlation-enrichment-service" e "device-fleet-service" — o catch-all
  ganharia prioridade (número menor = avaliado primeiro no ALB) sobre as
  rotas específicas de metade dos serviços, quebrando o roteamento deles.
  Resolvido calculando a prioridade do dashboard como
  `max([for r in local.path_rules : r.priority]...) + 1` — sempre a última
  regra avaliada, não importa quantos paths existam no resto do módulo.

  `deploy.yml`: adicionado ao path-filter, `ALL_SERVICES` e à lista do
  `workflow_dispatch`. O job `build-and-deploy` já era genérico o bastante
  (`context: services/${{ matrix.service }}`, ECR/ECS Service nomeados pelo
  próprio `matrix.service`) pra não precisar de nenhuma mudança de lógica —
  só reconhecer "dashboard" como um valor válido de serviço.

  Validado: `terraform fmt`/`validate` limpos; `terraform plan` com
  credenciais falsas (backend temporariamente trocado pra local, mesma
  técnica já documentada, restaurado depois) chegou a autenticar contra a
  AWS real (`InvalidClientTokenId`) sem nenhum erro de referência/schema —
  confirma que o grafo de recursos novo é semanticamente válido. **Nunca
  aplicado contra uma conta AWS real** (mesma situação do resto do módulo
  `platform`). README do módulo e `specs/11-dashboard-spec.md` (seção
  "Deploy") atualizados para refletir a infra real, não mais um plano.

  ---

  Pergunta separada respondida nesta sessão (só pesquisa, sem código): agora
  que sites/câmeras/gateways são entidades separadas, como o edge-agent sabe
  de qual câmera veio cada detecção pra dar o match certo? Verificado
  end-to-end (via subagente de pesquisa, código já existente de sessões
  anteriores) que isso **já está implementado por completo**, não é lacuna:
  - `GatewayConfig.cameras` é uma LISTA de `CameraConfig` (cada uma com seu
    próprio `camera_id`) — `services/edge-agent/src/edge_agent/infrastructure/config/models.py`.
  - `main.py` cria um `RtspFrameSource` E um `ProcessFrameUseCase` **por
    câmera** (não compartilhado) — necessário porque o estado do
    `ObjectTracker` não pode ser compartilhado entre câmeras (docstring de
    `process_frame.py`) — e itera todas a cada ciclo, cada uma já carimbada
    com seu próprio `camera_id` desde a captura (`RtspFrameSource.read_frame()`
    → `Frame.camera_id` → `ProcessFrameUseCase._build_event()` copia direto
    pro `DetectionEvent.camera_id` publicado).
  - Do lado de quem recebe, `event-ingestion-service` já valida esse
    `camera_id` contra o `camera-management-service`
    (`GET /api/v1/cameras/{id}/validate`, com cache local de 60s) antes de
    aceitar o evento — rejeita se a câmera não existir ou não estiver ativa.
  - Confere com o critério de aceite já documentado em
    `specs/01-edge-agent-spec.md`: "Conecta e mantém stream estável nas 2
    câmeras por 24h contínuas" — já era pra suportar N câmeras por gateway
    desde a sessão original de implementação, não é algo que precisasse ser
    ajustado agora por causa do multi-tenant leve.

  Pergunta de acompanhamento do usuário: mesmo com `camera_id` (UUID, sem
  ambiguidade possível mesmo entre câmeras de modelo igual em tenants
  diferentes) já correto ponta a ponta, o sistema sabe "esse dado é do
  tenant Y" nos outros serviços? Resposta: só via `camera-management-service`
  (único com `Camera.tenantId`) — `event-ingestion-service`,
  `correlation-enrichment-service`, `alerting-service`,
  `analytics-api-service` e `device-fleet-service` não têm `tenant_id`
  nenhum, trabalham só com `site_id`/`camera_id`, e confiam em quem os chama
  (hoje: só o dashboard, via `assertSiteBelongsToTenant`) pra já ter validado
  isso antes. Usuário confirmou explicitamente **manter assim por agora**
  (não estender `tenant_id` pros 5 serviços) — único consumidor real desses
  dados hoje é o dashboard, que já faz a checagem; com 1 tenant no piloto,
  sem risco prático. Revisitar quando um segundo tenant for onboarded de
  verdade.
```

## Bloqueios conhecidos

Os três bugs encontrados no teste E2E de 04-05/08/2026 (RF06 do edge-agent
quebrado contra media-service, RF08 do edge-agent quebrado contra
device-fleet-service, analytics-api-service devolvendo 403 em vez de 400)
foram corrigidos e revalidados em 05/08/2026 — ver Log de decisões acima e
TESTE-E2E.md, seção "Correções aplicadas". Não são mais bloqueios.

Os itens abaixo são próximos passos necessários antes do piloto físico, não
bloqueios (nenhuma dependência externa impede que aconteçam, só requerem
hardware/ambiente AWS real):

- Deploy real em AWS: `infra/terraform/bootstrap/` e
  `infra/terraform/github-oidc/` já foram aplicados de verdade (conta AWS
  161007500458, 06/08/2026) — bucket de state e a role de OIDC existem.
  `infra/terraform/platform/` (o módulo grande — VPC/ECS/RDS/ALB/S3/SQS/
  IAM/EFS/IoT/Glue, com custo real de NAT Gateway/ALB/RDS por hora) **ainda
  não foi aplicado**. `.github/workflows/deploy.yml` já está configurado
  para rodar de verdade (environment `production` e as 3 variáveis
  configuradas no GitHub) — o próximo push/dispatch vai de fato tentar
  `terraform apply` do módulo `platform`. Revisar o `terraform plan` com
  atenção antes de deixar isso rodar sem supervisão (ver
  infra/terraform/platform/README.md, seção "Validado nesta sessão").
- `audit-compliance-service`: `sentinel.integration.{media-service,event-ingestion-service}.token`
  não é configurado pela IaC (RF03 depende de um JWT de sistema que só existe
  via login humano — `auth-service` não tem fluxo de client-credentials,
  já registrado como bloqueio). Precisa ser configurado manualmente após o
  primeiro apply real.
- Validação em hardware físico do edge-agent (câmera RTSP, broker MQTT, Jetson,
  incluindo os execution providers TensorRT/CUDA do onnxruntime fornecido pelo
  JetPack — configurável desde 05/08/2026 via model_providers, mas nunca rodado
  contra uma GPU real).
- infra/terraform/iot-rules/ (criado 05/08/2026) validado só localmente
  (fmt/init/validate) — nunca aplicado (`terraform apply`) contra uma conta AWS
  real; revisar o `plan` com atenção (nomes de fila, região) antes do primeiro
  apply.
- device-fleet-service: a integração real com a AWS IoT Device Management/Data Plane
  (RF01/RF04) não foi exercitada em teste automatizado — LocalStack community não
  suporta esses serviços (Pro-only, confirmado nesta sessão). Testada apenas com
  fakes; validar contra uma conta AWS real (ou LocalStack Pro) antes do piloto.
- A regra do IoT Core que roteia os tópicos MQTT do device-fleet-service (telemetria,
  ack de rollout) para as filas SQS correspondentes é infraestrutura (IaC), não
  código deste serviço — precisa ser provisionada antes do piloto físico.
- analytics-api-service (RF05): não existe hoje, em nenhum serviço deste projeto, um
  pipeline que escreva eventos brutos no S3 particionado por site_id/data (o
  event-ingestion-service persiste em Postgres, não S3) nem a tabela do Glue Data
  Catalog que o AthenaHistoricalQueryAdapter assume — ambos são infraestrutura/dado,
  fora do escopo deste serviço. Além disso, Athena é Ultimate-only no LocalStack
  (confirmado nesta sessão), então a integração real do adapter com Athena/S3 não foi
  exercitada em teste automatizado (testado apenas com fake via @TestConfiguration,
  mesmo padrão do IoT no device-fleet-service). Provisionar o pipeline + tabela Glue e
  validar contra uma conta AWS real (ou LocalStack Pro) antes do piloto.
- audit-compliance-service (RF01): nenhum serviço deste projeto publica hoje na fila
  SQS `audit-inbound` (login no auth-service, alteração de cadastro no
  camera-management-service, exclusão de mídia no media-service, mudança de regra de
  alerta no alerting-service) — o contrato da mensagem foi definido nesta sessão (ver
  specs/progress.md, Log de decisões), mas produzir esses eventos exige uma sessão de
  implementação futura em cada um daqueles serviços.
- audit-compliance-service (RF03): o job de retenção depende de dois endpoints novos
  por serviço — `GET /api/v1/{media|events}/retention-inventory` e `DELETE
  /api/v1/{media|events}/retention?olderThan=` — que **não existem hoje** em
  media-service nem em event-ingestion-service (media-service só tem exclusão por
  item, `DELETE /api/v1/media/{event_id}`; event-ingestion-service não tem nenhum
  endpoint de exclusão). Contrato definido nesta sessão (ver
  MediaRetentionAdapter/RawEventRetentionAdapter), testado apenas contra stubs HTTP —
  precisa de uma sessão futura em cada um dos dois serviços para implementar os
  endpoints de verdade antes que RF03/RF04 funcionem de ponta a ponta em produção.
- audit-compliance-service: as chamadas do job de retenção a media-service/
  event-ingestion-service usam um JWT de sistema estático
  (`sentinel.integration.*.token`), pois não há fluxo de client-credentials/conta de
  serviço no auth-service — avaliar adicionar um antes do piloto, para não depender de
  um token de longa duração gerado manualmente.
