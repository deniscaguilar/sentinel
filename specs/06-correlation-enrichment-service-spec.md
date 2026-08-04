# Spec: correlation-enrichment-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, PostgreSQL, consumidor SQS
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: Consumidor de fila + REST API de leitura

## Contexto de negócio

Aplica regras de negócio sobre eventos já validados: deduplicação, correlação (mesmo
objeto abandonado gerando múltiplos eventos em frames seguidos deve virar 1 incidente),
e decide quando um evento vira um alerta acionável.

## Requisitos funcionais

- RF01: Consumir eventos validados da fila (SQS) publicada pelo `event-ingestion-service`
- RF02: Deduplicar eventos do mesmo tipo, mesma câmera, dentro de uma janela de tempo
  configurável (ex: mesmo objeto abandonado detectado a cada frame não vira N incidentes)
- RF03: Agrupar eventos correlatos em um `incident` (ex: pessoa parada em área
  restrita por período contínuo = 1 incidente, não 1 evento por segundo)
- RF04: Aplicar regras configuráveis por tipo de evento (ex: `object.abandoned` só
  vira alerta se `stationary_seconds > 120`)
- RF05: Publicar incidentes que atendem critério de alerta para `alerting-service`
- RF06: Expor consulta de incidentes (usado pelo `analytics-api-service`)

## Requisitos não funcionais

- RNF01: Janela de deduplicação configurável por tipo de evento, sem redeploy
  (via tabela de configuração, não hardcoded)
- RNF02: Processamento assíncrono, não pode bloquear a fila de ingestão

## Modelo de dados (schema `correlation`)

```
incidents(id uuid pk, incident_type text, site_id uuid, camera_id uuid,
          first_event_at timestamptz, last_event_at timestamptz, event_count int,
          status text, metadata jsonb)
incident_events(incident_id uuid fk, event_id uuid)
rule_configs(event_type text pk, dedup_window_seconds int, alert_threshold jsonb)
```

## API (principais endpoints)

```
GET  /api/v1/incidents?site_id=&status=&from=&to=
GET  /api/v1/incidents/{id}
PATCH /api/v1/rules/{event_type}     -> ajustar limiar sem redeploy
```

## Integrações

- **Entrada**: SQS (eventos validados)
- **Saída**: `alerting-service` (incidentes que viram alerta)
- Consumido por `analytics-api-service`

## Critérios de aceite (piloto)

- [ ] Sequência de detecções do mesmo objeto abandonado vira 1 incidente, não N
- [ ] Ajuste de `alert_threshold` via API muda comportamento sem redeploy
- [ ] Incidente aparece corretamente vinculado aos eventos que o originaram

## Fora de escopo (piloto)

- Correlação entre câmeras diferentes (ex: mesma pessoa em 2 câmeras) — exige
  tracking multi-câmera, fica para fase futura
- Machine learning para tuning automático de limiares (regras são configuradas manualmente)
