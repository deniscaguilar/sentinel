# Sentinel — Overview e convenções

Sentinel é a plataforma de visão computacional com IA para monitoramento, prevenção
de incidentes e inteligência operacional a partir de câmeras IP. Este documento
define as convenções compartilhadas entre todos os microsserviços. Cada microsserviço
tem seu próprio arquivo de spec (`NN-nome-do-servico.md`) seguindo o padrão SDD. Este
overview deve ser lido antes de qualquer spec individual.

## Contexto do projeto

Fase atual: piloto em 1 agência, 2 câmeras IP (VIP 3230), com objetivo de validar a
arquitetura antes de expandir para ~20.000 câmeras. O nome e a estrutura do projeto
já são definitivos — o que evolui é o escopo, não o repositório. Reconhecimento
facial está **fora de escopo** nesta fase — será tratado em fase futura, com spec
próprio quando ativado.

Padrões de arquitetura e código (Clean Architecture nos serviços Java, estrutura e
ferramentas do `edge-agent` em Python) estão documentados separadamente em
`architecture-patterns.md` — leia esse arquivo antes de implementar qualquer serviço.

Desenvolvedor único (humano) + Claude Code, com IA de ponta a ponta no desenvolvimento.
Por isso cada spec é autocontido o suficiente para gerar uma sessão de implementação
sem precisar do restante da conversa como contexto.

## Arquitetura geral

```
Câmeras IP (RTSP/ONVIF)
  -> edge-agent (Python + YOLOX, roda no gateway local)
  -> MQTT/TLS -> AWS IoT Core
  -> microsserviços Java/Spring Boot (ECS Fargate)
  -> RDS PostgreSQL (dados operacionais/hot) + S3/Athena (dados de eventos/cold)
  -> dashboard (REST/JSON)
```

## Stack por serviço

| Serviço | Stack | Camada |
|---|---|---|
| edge-agent | Python 3.11 + YOLOX (Apache 2.0 license) | Edge |
| camera-management-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| device-fleet-service | Java 25 + Spring Boot 4.1.0 + AWS IoT Device Management SDK | Cloud |
| event-ingestion-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| media-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| correlation-enrichment-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| alerting-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| analytics-api-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| auth-service | Java 25 + Spring Boot 4.1.0 + Spring Security | Cloud |
| audit-compliance-service | Java 25 + Spring Boot 4.1.0 | Cloud |
| dashboard | Next.js + TypeScript | Frontend |

Todos os serviços Java: Maven, Java 25, Spring Boot 4.1.0, PostgreSQL via Spring Data JPA,
empacotados como imagem Docker, deploy em ECS Fargate.

## Contrato de evento padrão (envelope)

Todo evento que sai do `edge-agent` e circula entre os serviços Java segue este envelope.
Isso é o contrato mais importante do sistema — qualquer mudança precisa ser versionada.

```json
{
  "schema_version": "1.0",
  "event_id": "uuid-v4",
  "event_type": "object.abandoned | person.count | person.loitering | restricted_area.breach | device_usage.detected | queue.detected",
  "site_id": "uuid",
  "camera_id": "uuid",
  "gateway_id": "uuid",
  "detected_at": "ISO 8601 UTC",
  "received_at": "ISO 8601 UTC",
  "confidence": 0.0,
  "metadata": { },
  "media_ref": "s3://bucket/key ou null"
}
```

- `metadata` varia por `event_type` — cada spec de serviço que consome eventos detalha
  o shape esperado para os tipos que processa.
- Schema validado com JSON Schema em ambas as pontas (Python e Java) antes de qualquer
  mudança ser aceita em produção.

## Convenções de API (serviços Java)

- REST, JSON, versionado em path: `/api/v1/...`
- Autenticação: Bearer token (JWT) emitido pelo `auth-service`, validado via filtro
  Spring Security em todos os serviços
- Erros: RFC 7807 (`application/problem+json`)
- Paginação: `page`, `size`, `sort` como query params, resposta com `content`, `totalElements`, `totalPages`
- Health check: `/actuator/health` (Spring Actuator) em todos os serviços

## Convenções de dados

- Dados operacionais (cadastro, config, usuários) → RDS PostgreSQL, schema por serviço
  (`camera_mgmt`, `auth`, etc.) no mesmo cluster no piloto
- Dados de eventos (alto volume, append-only) → S3 (particionado por `site_id/date`) +
  consulta via Athena
- Nenhum serviço acessa a tabela de outro diretamente — comunicação sempre via API ou evento

## Ordem sugerida de implementação com Claude Code

1. `auth-service` (todos os outros dependem de autenticação)
2. `camera-management-service`
3. `event-ingestion-service`
4. `edge-agent`
5. `media-service`
6. `correlation-enrichment-service`
7. `alerting-service`
8. `device-fleet-service`
9. `analytics-api-service`
10. `audit-compliance-service` (pode rodar em paralelo, é transversal)
11. `dashboard` (depende de todos os anteriores estarem com API estável)

## Fora de escopo em todos os serviços (piloto)

- Reconhecimento facial e qualquer dado biométrico
- Multi-tenant "completo" — desde 06/08/2026 há um modelo leve de `tenant_id`
  em `auth-service`/`camera-management-service` (ver `specs/progress.md` e
  `11-dashboard-spec.md`), mas o piloto continua operando com 1 tenant/1 site;
  os demais serviços ainda não conhecem `tenant_id`
- Alta disponibilidade Multi-AZ (fica para fase de expansão)
- Internacionalização (i18n)
