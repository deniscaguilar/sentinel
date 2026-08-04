# Spec: event-ingestion-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, PostgreSQL, cliente AWS IoT Core
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: Consumidor de eventos (IoT Core) + REST API de leitura

## Contexto de negócio

Primeira porta de entrada dos eventos gerados pelo `edge-agent` na nuvem. Valida,
persiste e repassa para o `correlation-enrichment-service`. É o ponto onde o contrato
de evento (schema) é garantido — se o schema não bate, o evento é rejeitado aqui, não
mais adiante.

## Requisitos funcionais

- RF01: Consumir mensagens do tópico `sites/{site_id}/events` no IoT Core
- RF02: Validar o evento contra o JSON Schema do envelope padrão (ver overview) e
  contra o schema específico do `event_type`
- RF03: Validar que `camera_id` existe e está ativa, consultando
  `camera-management-service` (com cache local curto, ex. 60s, para não sobrecarregar)
- RF04: Persistir evento validado (dado operacional recente) e publicar para fila
  interna (SQS) consumida pelo `correlation-enrichment-service`
- RF05: Eventos inválidos vão para uma fila de dead-letter com motivo da rejeição,
  não são descartados silenciosamente
- RF06: Expor endpoint de consulta de eventos brutos recentes (para debug/suporte,
  não para o dashboard final — isso é o `analytics-api-service`)

## Requisitos não funcionais

- RNF01: Processar evento em < 500ms do recebimento até a publicação na fila interna
- RNF02: Não perder evento em caso de falha do serviço — consumo do IoT Core deve ser
  com ack manual após persistência confirmada

## Modelo de dados (schema `event_ingestion`)

```
raw_events(id uuid pk, event_type text, site_id uuid, camera_id uuid, gateway_id uuid,
           detected_at timestamptz, received_at timestamptz, confidence numeric,
           metadata jsonb, media_ref text, schema_version text)
rejected_events(id uuid pk, payload jsonb, reason text, received_at timestamptz)
```

Nota: `raw_events` é dado de alto volume — no piloto fica em RDS, mas o desenho já
prevê migração para o padrão hot/cold (eventos > N dias movidos para S3/Athena) na
expansão. Ver overview, seção "Convenções de dados".

## API (principais endpoints)

```
GET /api/v1/events?site_id=&camera_id=&from=&to=&event_type=   (paginado, uso interno/debug)
GET /api/v1/events/rejected                                     (debug de schema)
```

## Integrações

- **Entrada**: AWS IoT Core (MQTT)
- **Saída**: SQS → `correlation-enrichment-service`
- **Consulta**: `camera-management-service` (validação de câmera)

## Critérios de aceite (piloto)

- [ ] Evento publicado pelo `edge-agent` aparece em `raw_events` em < 1s
- [ ] Evento com schema inválido cai em `rejected_events` com motivo claro
- [ ] Evento de câmera inexistente/inativa é rejeitado

## Fora de escopo (piloto)

- Deduplicação de eventos (fica no `correlation-enrichment-service`)
- Particionamento de tabela por data (avaliar quando o volume do piloto justificar)
