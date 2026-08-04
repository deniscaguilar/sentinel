# Spec: device-fleet-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, AWS IoT Device Management SDK, PostgreSQL
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: REST API + consumidor de telemetria MQTT

## Contexto de negócio

Gerencia a frota de edge gateways: saúde, versão de modelo em execução, e disparo de
atualizações. No piloto é 1 gateway, mas o serviço já deve ser desenhado para a escala
de milhares — é o maior risco operacional identificado na expansão, então vale
implementar certo desde o piloto em vez de recriar depois.

## Requisitos funcionais

- RF01: Registrar gateway na AWS IoT Device Management no momento do provisionamento
  (certificado X.509, thing name)
- RF02: Receber e armazenar telemetria periódica do `edge-agent` (uptime, FPS, uso de
  CPU/GPU, câmeras conectadas, timestamp do último heartbeat)
- RF03: Expor endpoint de status da frota: quantos gateways online, offline, com
  telemetria atrasada (> 5 min sem heartbeat = suspeito)
- RF04: Disparar atualização de versão do modelo YOLOX para um gateway específico ou
  grupo de gateways (comando via MQTT, gateway confirma aplicação)
- RF05: Alertar (via `alerting-service`) quando um gateway ficar offline por mais de
  um limiar configurável

## Requisitos não funcionais

- RNF01: Suportar heartbeat de até 20.000 gateways sem degradação (desenhar para essa
  escala mesmo com 1 gateway no piloto)
- RNF02: Comando de atualização de modelo deve ser idempotente e ter confirmação de
  aplicação (não apenas "enviei", mas "gateway confirmou que aplicou")

## Modelo de dados (schema `device_fleet`)

```
gateways(id uuid pk, site_id uuid, iot_thing_name text, model_version text,
         status text, last_heartbeat_at timestamptz)
heartbeats(id bigserial pk, gateway_id uuid fk, cpu_pct numeric, gpu_pct numeric,
           fps numeric, cameras_connected int, received_at timestamptz)
model_rollouts(id uuid pk, target_model_version text, gateway_ids uuid[],
               status text, created_at timestamptz)
```

## API (principais endpoints)

```
GET    /api/v1/fleet/status
GET    /api/v1/fleet/gateways/{id}/telemetry
POST   /api/v1/fleet/rollouts               -> dispara atualização de modelo
GET    /api/v1/fleet/rollouts/{id}
```

## Tópicos MQTT

```
sites/{site_id}/gateways/{gateway_id}/telemetry   (subscribe)
sites/{site_id}/gateways/{gateway_id}/commands    (publish, ex: update_model)
```

## Integrações

- AWS IoT Device Management (registro, certificados)
- `alerting-service` (gateway offline)
- `camera-management-service` (validar site/gateway associados)

## Critérios de aceite (piloto)

- [ ] Gateway do piloto registrado e enviando heartbeat a cada 60s
- [ ] Simulação de gateway offline gera alerta em até 5 min
- [ ] Rollout de nova versão de modelo testado end-to-end (comando -> aplicação -> confirmação)

## Fora de escopo (piloto)

- Rollout gradual/canary entre milhares de gateways (piloto testa o mecanismo com 1)
- Rollback automático de modelo com falha de aplicação
