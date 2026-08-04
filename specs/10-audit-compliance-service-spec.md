# Spec: audit-compliance-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, PostgreSQL
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: Consumidor de eventos de auditoria (transversal) + REST API

## Contexto de negócio

Trilha de auditoria de ações sensíveis na plataforma e ponto único de controle de
retenção de dados. Mesmo sem reconhecimento facial no piloto, imagem de pessoa
capturada por câmera é dado pessoal — este serviço existe para que retenção e
exclusão de dados sejam rastreáveis e demonstráveis, não para "compliance de biometria"
especificamente.

## Requisitos funcionais

- RF01: Registrar eventos de auditoria emitidos pelos demais serviços (quem fez o quê,
  quando): login, alteração de cadastro, exclusão de mídia, mudança de regra de alerta
- RF02: Expor consulta de trilha de auditoria filtrável por usuário, ação, período
- RF03: Job periódico que aplica política de retenção configurada (aciona exclusão no
  `media-service` e purga de `raw_events` antigos além do prazo definido)
- RF04: Gerar relatório de retenção: o que existe, há quanto tempo, quando será
  excluído — usado para demonstrar conformidade se solicitado

## Requisitos não funcionais

- RNF01: Registro de auditoria é append-only — nenhum serviço pode editar ou apagar
  um registro de auditoria já gravado
- RNF02: Job de retenção deve ser auditável (logar o que foi excluído e quando)

## Modelo de dados (schema `audit`)

```
audit_log(id bigserial pk, actor_user_id uuid, action text, resource_type text,
          resource_id text, details jsonb, occurred_at timestamptz)
retention_policies(resource_type text pk, retention_days int)
retention_runs(id uuid pk, executed_at timestamptz, resource_type text,
               records_purged int)
```

## API (principais endpoints)

```
GET  /api/v1/audit/log?actor=&action=&from=&to=
GET  /api/v1/audit/retention-report
PATCH /api/v1/audit/retention-policies/{resource_type}
```

## Integrações

- Recebe eventos de auditoria dos demais serviços (via evento assíncrono, não
  bloqueante — nenhum serviço deve falhar uma operação porque a auditoria está fora do ar)
- Aciona exclusão no `media-service` e purga em `event-ingestion-service` conforme
  política de retenção

## Critérios de aceite (piloto)

- [ ] Ações de login, cadastro de câmera e exclusão de mídia aparecem na trilha
- [ ] Job de retenção executa e purga corretamente dados de teste além do prazo
- [ ] Relatório de retenção reflete o estado real dos dados

## Fora de escopo (piloto)

- Exportação de relatório em formato específico para órgão regulador (formato livre
  no piloto, ajustar se e quando exigido)
- Anonimização automática (a política no piloto é exclusão, não anonimização)
