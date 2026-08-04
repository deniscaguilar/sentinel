# Prompts iniciais de sessão — Sentinel

Prompts prontos para colar como primeira mensagem dentro da sessão do Claude Code
— um por serviço, já preenchidos com o spec, as dependências e o escopo de RFs
correspondentes. Não são comandos de terminal: você digita `claude` de dentro da
pasta do serviço e cola o prompt na conversa que abre.

## Como rodar (vale para todos os prompts abaixo)

```bash
cd sentinel/services/<nome-do-servico>
claude
```

O `CLAUDE.md` da raiz do `sentinel/` é carregado automaticamente por herança de
diretório, mesmo rodando de dentro da pasta do serviço — não precisa apontar pra
ele manualmente. Depois de abrir a sessão, rode `/context` pra confirmar que ele
foi carregado antes de colar o prompt.

Ordem sugerida (definida em `specs/00-overview.md`): `auth-service` →
`camera-management-service` → `event-ingestion-service` → `edge-agent` →
`media-service` → `correlation-enrichment-service` → `alerting-service` →
`device-fleet-service` → `analytics-api-service` → `audit-compliance-service`.

---

## 1. auth-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md.
3. Leia specs/architecture-patterns.md.
4. Leia specs/09-auth-service-spec.md.
5. Leia specs/progress.md — confirme que auth-service está "não iniciado" e que
   esta é a primeira sessão deste serviço.

Como esta é a primeira sessão do auth-service, busque e confirme a documentação
atual do Spring Boot 4.1.0 e as mudanças relevantes do Java 25 antes de gerar
código — especialmente configuração de Spring Security e SecurityFilterChain,
já que o serviço depende disso.

Implemente o auth-service dentro da estrutura Clean Architecture já criada em
services/auth-service/ (não recrie as pastas — elas já existem com
package-info.java documentando cada camada). Siga rigorosamente a regra de
dependência descrita em specs/architecture-patterns.md.

Escopo desta sessão, conforme specs/09-auth-service-spec.md:
- RF01: login com e-mail/senha, retorna JWT (access token curto + refresh token)
- RF02: modelo de roles (admin, operador, visualizador)
- RF03: mecanismo de validação de token para os demais serviços
- RF04: CRUD de usuários (restrito a admin)
- RF05: expiração e revogação de refresh token
- Requisitos não funcionais: hash bcrypt, JWT RS256, rate limiting no login

O pom.xml já tem as dependências jjwt adicionadas — confirme se as versões ainda
são as mais recentes estáveis como parte da verificação de documentação.

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do auth-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 2. camera-management-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/02-camera-management-service-spec.md.
4. Leia specs/progress.md — confirme o status de camera-management-service e que
   auth-service já está concluído (dependência de autenticação nas escritas).

Se a coluna "Docs verificadas" de camera-management-service ainda estiver "não",
esta é a primeira sessão dele: confirme a documentação atual do Spring Boot 4.1.0
e do Java 25 relevante (Spring Data JPA, validação de request) antes de gerar
código.

Implemente camera-management-service dentro da estrutura Clean Architecture já
criada em services/camera-management-service/. Siga a regra de dependência de
specs/architecture-patterns.md.

Escopo desta sessão, conforme specs/02-camera-management-service-spec.md:
- RF01: CRUD de Site (agência/unidade)
- RF02: CRUD de Camera (modelo, rtsp_url, status, zonas em JSON)
- RF03: CRUD de Gateway (câmeras associadas, versão do modelo)
- RF04: endpoint de validação (dado camera_id, confirmar se existe e está ativa)
  — este endpoint é consumido pelo event-ingestion-service, priorize-o
- RF05: histórico de mudança de status de câmera
- Requisito não funcional: RF04 deve responder em < 100ms (é chamado em caminho
  de processamento de evento por outro serviço) — valide com teste de performance
  simples, não só funcional
- Escritas exigem autenticação com role admin ou operador (integrar com o JWT
  emitido pelo auth-service)

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do camera-management-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 3. event-ingestion-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/04-event-ingestion-service-spec.md.
4. Leia specs/progress.md — confirme que camera-management-service já está
   concluído (RF03 deste serviço depende do endpoint de validação dele).

Se a coluna "Docs verificadas" de event-ingestion-service ainda estiver "não",
esta é a primeira sessão dele: confirme a documentação atual do Spring Boot 4.1.0
relevante (consumo de fila, configuração de cliente AWS) antes de gerar código.

Implemente event-ingestion-service dentro da estrutura Clean Architecture já
criada em services/event-ingestion-service/. Siga a regra de dependência de
specs/architecture-patterns.md.

Escopo desta sessão, conforme specs/04-event-ingestion-service-spec.md:
- RF01: consumir mensagens de eventos (via AWS SQS — dependência já adicionada
  no pom.xml; a ingestão do IoT Core chega até aqui via regra do IoT Core
  roteando para SQS)
- RF02: validar o evento contra o JSON Schema do envelope padrão (ver
  specs/00-overview.md, seção "Contrato de evento padrão") — dependência
  json-schema-validator já está no pom.xml
- RF03: validar camera_id via chamada REST ao camera-management-service
  (RF04 dele), com cache local curto (~60s) para não sobrecarregar
- RF04: persistir evento validado e publicar para fila interna consumida pelo
  correlation-enrichment-service
- RF05: eventos inválidos vão para fila de dead-letter com motivo da rejeição
- RF06: endpoint de consulta de eventos brutos recentes (uso interno/debug)
- Requisito não funcional: processar evento em < 500ms do recebimento até a
  publicação na fila interna; ack manual após persistência confirmada (não pode
  perder evento em caso de falha do serviço)

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do event-ingestion-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 4. edge-agent (Python)

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md.
3. Leia specs/architecture-patterns.md.
4. Leia specs/01-edge-agent-spec.md.
5. Leia specs/progress.md — confirme que auth-service, camera-management-service
   e event-ingestion-service já estão implementados (o edge-agent depende do
   contrato de evento validado por eles e do cadastro de câmeras). Se não
   estiverem, avise antes de continuar em vez de assumir que o contrato de
   evento não vai mudar.

Como esta é a primeira sessão do edge-agent, confirme se as versões de
opencv-python-headless, boto3, paho-mqtt e YOLOX no pyproject.toml ainda são as
estáveis mais recentes antes de gerar código.

Implemente o edge-agent dentro da estrutura já criada em services/edge-agent/
(domain, application/ports, application/use_cases, infrastructure/*). Siga a
regra de dependência descrita em specs/architecture-patterns.md — domain não pode
importar cv2, paho.mqtt ou boto3.

Escopo desta sessão, conforme specs/01-edge-agent-spec.md:
- RF01 a RF08 (conexão RTSP, inferência YOLOX, montagem do envelope de evento,
  clipes, publicação MQTT, upload S3 assíncrono, fila local de resiliência,
  telemetria de saúde)
- Comece pelo use case ProcessFrameUseCase (assinatura já criada em
  application/use_cases/process_frame.py) e pelos adapters em infrastructure/

Ao final da sessão:
1. Rode uv run pytest e uv run ruff check . — garanta que passam.
2. Atualize specs/progress.md:
   - status do edge-agent (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (edge-agent libs — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 5. media-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/05-media-service-spec.md.
4. Leia specs/progress.md — confirme o status de media-service e dos serviços
   que ele integra (edge-agent como consumidor de upload, analytics-api-service
   e dashboard como consumidores de leitura).

Se a coluna "Docs verificadas" de media-service ainda estiver "não", esta é a
primeira sessão dele: confirme a documentação atual do Spring Boot 4.1.0 e do
AWS SDK v2 para S3 (geração de URL pré-assinada) antes de gerar código.

Implemente media-service dentro da estrutura Clean Architecture já criada em
services/media-service/. Siga a regra de dependência de
specs/architecture-patterns.md. A dependência software.amazon.awssdk:s3 já está
no pom.xml.

Escopo desta sessão, conforme specs/05-media-service-spec.md:
- RF01: emitir URL pré-assinada de upload (PUT), dado um event_id esperado
- RF02: registrar metadado do arquivo após upload confirmado
- RF03: emitir URL pré-assinada de leitura (GET) temporária
- RF04: aplicar política de retenção (mover para storage class mais barata após
  N dias, deletar após M dias — configurável, não hardcoded)
- RF05: endpoint de exclusão antecipada de mídia (uso de compliance/LGPD)
- Requisito não funcional: URL de upload deve expirar em minutos, não horas;
  nenhum arquivo acessível publicamente sem URL assinada

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do media-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 6. correlation-enrichment-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/06-correlation-enrichment-service-spec.md.
4. Leia specs/progress.md — confirme que event-ingestion-service já está
   concluído (este serviço consome a fila SQS publicada por ele).

Se a coluna "Docs verificadas" de correlation-enrichment-service ainda estiver
"não", esta é a primeira sessão dele: confirme a documentação atual do Spring
Boot 4.1.0 relevante para consumo assíncrono de fila antes de gerar código.

Implemente correlation-enrichment-service dentro da estrutura Clean Architecture
já criada em services/correlation-enrichment-service/. Siga a regra de
dependência de specs/architecture-patterns.md. A dependência
software.amazon.awssdk:sqs já está no pom.xml.

Escopo desta sessão, conforme specs/06-correlation-enrichment-service-spec.md:
- RF01: consumir eventos validados da fila publicada pelo event-ingestion-service
- RF02: deduplicar eventos do mesmo tipo/câmera dentro de uma janela de tempo
  configurável
- RF03: agrupar eventos correlatos em um incident
- RF04: aplicar regras configuráveis por tipo de evento (via tabela de
  configuração, sem redeploy)
- RF05: publicar incidentes que atendem critério de alerta para o
  alerting-service
- RF06: expor consulta de incidentes (será consumido pelo analytics-api-service)
- Requisito não funcional: processamento assíncrono não pode bloquear a fila de
  ingestão

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do correlation-enrichment-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 7. alerting-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/07-alerting-service-spec.md.
4. Leia specs/progress.md — confirme que correlation-enrichment-service já está
   concluído (este serviço consome os incidentes alertáveis publicados por ele).

Se a coluna "Docs verificadas" de alerting-service ainda estiver "não", esta é a
primeira sessão dele: confirme a documentação atual do Spring Boot 4.1.0 e do AWS
SDK v2 para SNS/SQS antes de gerar código.

Implemente alerting-service dentro da estrutura Clean Architecture já criada em
services/alerting-service/. Siga a regra de dependência de
specs/architecture-patterns.md. As dependências software.amazon.awssdk:sqs e
software.amazon.awssdk:sns já estão no pom.xml.

Escopo desta sessão, conforme specs/07-alerting-service-spec.md:
- RF01: consumir incidentes marcados como alertáveis
- RF02: determinar destinatário(s) com base em regra configurável por
  site/tipo de incidente
- RF03: enviar notificação via e-mail (SNS) — desenhar a interface de forma que
  outros canais (webhook, SMS) possam ser adicionados depois sem mudar o
  contrato do serviço
- RF04: registrar histórico de alertas enviados, com status de entrega
- RF05: permitir marcar um alerta como reconhecido (acknowledged) via API
- Requisitos não funcionais: alerta enviado em até 30s; falha de envio não pode
  travar o processamento de novos incidentes (retry com backoff + dead-letter)

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do alerting-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 8. device-fleet-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/03-device-fleet-service-spec.md.
4. Leia specs/progress.md — confirme que alerting-service já está concluído
   (RF05 deste serviço depende dele para notificar gateway offline).

Se a coluna "Docs verificadas" de device-fleet-service ainda estiver "não", esta
é a primeira sessão dele: confirme a documentação atual do Spring Boot 4.1.0 e do
AWS SDK v2 para IoT/IoT Device Management antes de gerar código.

Implemente device-fleet-service dentro da estrutura Clean Architecture já criada
em services/device-fleet-service/. Siga a regra de dependência de
specs/architecture-patterns.md. As dependências software.amazon.awssdk:iot e
software.amazon.awssdk:iotdataplane já estão no pom.xml.

Escopo desta sessão, conforme specs/03-device-fleet-service-spec.md:
- RF01: registrar gateway na AWS IoT Device Management (certificado X.509,
  thing name) no momento do provisionamento
- RF02: receber e armazenar telemetria periódica do edge-agent (uptime, FPS,
  CPU/GPU, câmeras conectadas, timestamp do último heartbeat)
- RF03: expor status da frota (online, offline, telemetria atrasada)
- RF04: disparar atualização de versão de modelo YOLOX para gateway(s), com
  confirmação de aplicação (não apenas "enviei" — "confirmou que aplicou")
- RF05: alertar via alerting-service quando gateway ficar offline além de um
  limiar configurável
- Requisito não funcional: desenhar para suportar até 20.000 gateways, mesmo
  testando com 1 no piloto — não hardcode limites que só funcionam em pequena
  escala

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do device-fleet-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 9. analytics-api-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/08-analytics-api-service-spec.md.
4. Leia specs/progress.md — confirme que correlation-enrichment-service e
   alerting-service já estão concluídos (este serviço só lê dados deles, não
   tem lógica de negócio própria).

Se a coluna "Docs verificadas" de analytics-api-service ainda estiver "não",
esta é a primeira sessão dele: confirme a documentação atual do Spring Boot
4.1.0 e do AWS SDK v2 para Athena/S3 antes de gerar código.

Implemente analytics-api-service dentro da estrutura Clean Architecture já
criada em services/analytics-api-service/. Siga a regra de dependência de
specs/architecture-patterns.md. As dependências software.amazon.awssdk:athena e
software.amazon.awssdk:s3 já estão no pom.xml.

Escopo desta sessão, conforme specs/08-analytics-api-service-spec.md:
- RF01: indicadores gerais por site (total de incidentes por tipo/período/status)
- RF02: série temporal de contagem de pessoas/fluxo
- RF03: listagem de incidentes recentes com link para mídia associada (via
  media-service)
- RF04: exportação de relatório em CSV para um intervalo de datas
- RF05: consulta de dados históricos (além do período retido em RDS) via Athena
  sobre o S3 — trate essa consulta como assíncrona/mais lenta no frontend, não
  como chamada síncrona rápida
- Requisito não funcional: endpoints de dashboard devem responder em < 1s para
  os últimos 30 dias (dados quentes)

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do analytics-api-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```

---

## 10. audit-compliance-service

```
Este é o projeto Sentinel (visão computacional com IA). Antes de qualquer código:

1. Leia CLAUDE.md na raiz do projeto.
2. Leia specs/00-overview.md e specs/architecture-patterns.md.
3. Leia specs/10-audit-compliance-service-spec.md.
4. Leia specs/progress.md — este serviço é transversal e pode ser implementado
   em paralelo aos demais, mas confirme quais serviços já emitem eventos de
   auditoria (RF01 depende deles existirem para ter o que registrar).

Se a coluna "Docs verificadas" de audit-compliance-service ainda estiver "não",
esta é a primeira sessão dele: confirme a documentação atual do Spring Boot
4.1.0 relevante (agendamento de job, consumo de evento assíncrono) antes de
gerar código.

Implemente audit-compliance-service dentro da estrutura Clean Architecture já
criada em services/audit-compliance-service/. Siga a regra de dependência de
specs/architecture-patterns.md.

Escopo desta sessão, conforme specs/10-audit-compliance-service-spec.md:
- RF01: registrar eventos de auditoria emitidos pelos demais serviços (login,
  alteração de cadastro, exclusão de mídia, mudança de regra de alerta) —
  registro append-only, nenhum serviço edita ou apaga um registro já gravado
- RF02: expor consulta de trilha de auditoria filtrável por usuário/ação/período
- RF03: job periódico que aplica política de retenção configurada (aciona
  exclusão no media-service e purga de raw_events antigos)
- RF04: gerar relatório de retenção (o que existe, há quanto tempo, quando será
  excluído)
- Requisito não funcional: o job de retenção deve ser auditável — logar o que
  foi excluído e quando

Ao final da sessão:
1. Rode os testes e garanta que compilam e passam.
2. Atualize specs/progress.md:
   - status do audit-compliance-service (em andamento / concluído / testado)
   - coluna "Docs verificadas": sim (Spring Boot 4.1.0 / Java 25 — [data de hoje])
   - registre qualquer desvio do spec na seção "Log de decisões"
```
