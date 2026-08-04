# Spec: analytics-api-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, PostgreSQL (leitura), Athena (consulta histórica)
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: REST API (somente leitura/agregação)

## Contexto de negócio

Único serviço que o dashboard consome diretamente. Agrega dados de incidentes, alertas
e mídia em indicadores e séries temporais — não tem lógica de negócio própria, é uma
camada de leitura e agregação sobre os outros serviços.

## Requisitos funcionais

- RF01: Endpoint de indicadores gerais por site: total de incidentes por tipo, período,
  status
- RF02: Série temporal de contagem de pessoas / fluxo (para gráfico no dashboard)
- RF03: Listagem de incidentes recentes com link para mídia associada
  (via `media-service`)
- RF04: Exportação de relatório em CSV para um intervalo de datas
- RF05: Para consultas sobre dados históricos (além do período retido em RDS),
  consultar via Athena sobre o S3 (camada "cold")

## Requisitos não funcionais

- RNF01: Endpoints de dashboard devem responder em < 1s para os últimos 30 dias
  (dados quentes); consultas históricas via Athena podem ter latência maior, e o
  frontend deve tratar isso como "carregando relatório", não como chamada síncrona rápida
- RNF02: Todo endpoint requer autenticação, sem exceção

## Modelo de dados

Não possui tabelas próprias de escrita — é uma camada de agregação. Pode manter
views materializadas em `analytics` schema para performance de dashboard, atualizadas
periodicamente a partir dos dados de `correlation` e `alerting`.

```
mv_daily_incident_counts(site_id, incident_type, day, count)
mv_camera_uptime(camera_id, day, uptime_pct)
```

## API (principais endpoints)

```
GET /api/v1/analytics/summary?site_id=&from=&to=
GET /api/v1/analytics/people-flow?site_id=&camera_id=&from=&to=
GET /api/v1/analytics/incidents/recent?site_id=&limit=
GET /api/v1/analytics/export?site_id=&from=&to=&format=csv
```

## Integrações

- Consulta `correlation-enrichment-service` e `alerting-service` (dados operacionais)
- Consulta Athena/S3 para dados históricos
- Consulta `media-service` para gerar links de visualização de mídia

## Critérios de aceite (piloto)

- [ ] Dashboard exibe indicadores dos 2 casos de uso ativos com dados reais do piloto
- [ ] Exportação CSV funcional para o período do piloto
- [ ] Consulta histórica via Athena testada com dados de teste no S3

## Fora de escopo (piloto)

- Dashboards customizáveis pelo usuário (piloto tem visualizações fixas)
- Comparação entre sites (piloto tem 1 site)
