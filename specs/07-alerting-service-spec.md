# Spec: alerting-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, PostgreSQL, AWS SNS/SQS
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: Consumidor de fila + REST API

## Contexto de negócio

Transforma incidentes em notificações para pessoas reais. Desacoplado do
`correlation-enrichment-service` via fila para que canais de notificação (e-mail,
webhook, futuramente SMS) possam ser adicionados sem tocar na lógica de detecção.

## Requisitos funcionais

- RF01: Consumir incidentes marcados como alertáveis
- RF02: Determinar destinatário(s) com base em regras simples por site/tipo de
  incidente (config, não hardcoded)
- RF03: Enviar notificação via e-mail (SNS) no piloto; desenho deve permitir adicionar
  webhook e SMS sem mudar a interface do serviço
- RF04: Registrar histórico de alertas enviados, com status de entrega
- RF05: Permitir que um usuário marque um alerta como "reconhecido"
  (acknowledged) via API, para rastreabilidade de resposta

## Requisitos não funcionais

- RNF01: Alerta deve ser enviado em até 30s após o incidente ser publicado
- RNF02: Falha de envio não pode travar o processamento de novos alertas (retry com
  backoff, fila de dead-letter para falhas persistentes)

## Modelo de dados (schema `alerting`)

```
alerts(id uuid pk, incident_id uuid, site_id uuid, channel text, recipient text,
       status text, sent_at timestamptz, acknowledged_at timestamptz, acknowledged_by uuid)
notification_rules(site_id uuid, incident_type text, channel text, recipients text[])
```

## API (principais endpoints)

```
GET   /api/v1/alerts?site_id=&status=&from=&to=
PATCH /api/v1/alerts/{id}/acknowledge
POST  /api/v1/notification-rules
```

## Integrações

- **Entrada**: fila de incidentes do `correlation-enrichment-service`
- **Saída**: AWS SNS (e-mail no piloto)
- Consumido por `analytics-api-service` (histórico de alertas no dashboard)

## Critérios de aceite (piloto)

- [ ] Incidente de teste gera e-mail de alerta em até 30s
- [ ] Falha simulada de envio não derruba o consumo de novos incidentes
- [ ] Alerta marcado como reconhecido reflete no histórico

## Fora de escopo (piloto)

- Canais SMS e webhook (desenho permite adicionar, implementação fica pra depois)
- Escalonamento automático (reenviar para outro destinatário se não reconhecido em X min)
