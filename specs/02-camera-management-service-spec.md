# Spec: camera-management-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, Spring Data JPA, PostgreSQL
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: REST API

## Contexto de negócio

Fonte da verdade para cadastro de sites, câmeras e gateways. Todo outro serviço que
precisa saber "essa câmera existe, pertence a que site, está ativa" consulta este
serviço — nunca duplica esse dado.

## Requisitos funcionais

- RF01: CRUD de `Site` (agência/unidade): id, nome, endereço, status
- RF02: CRUD de `Camera`: id, site_id, modelo (VIP 3230/3240), ip/rtsp_url, status
  (ativa/inativa/manutenção), zonas configuradas (JSON com polígonos)
- RF03: CRUD de `Gateway`: id, site_id, câmeras associadas, versão do modelo YOLOX
  em execução
- RF04: Endpoint de validação usado por outros serviços: dado um `camera_id`, confirmar
  se existe e está ativa (evita eventos de câmera desconhecida/desativada)
- RF05: Histórico de mudança de status (auditoria simples de quando uma câmera saiu
  do ar)

## Requisitos não funcionais

- RNF01: Consulta de validação (RF04) deve responder em < 100ms — é chamada por
  outros serviços em caminho de processamento de evento
- RNF02: Todas as escritas exigem autenticação de usuário com role `admin` ou `operador`

## Modelo de dados (schema `camera_mgmt`)

```
sites(id uuid pk, name text, address text, status text, created_at timestamptz)
cameras(id uuid pk, site_id uuid fk, model text, rtsp_url text, status text,
        zones jsonb, created_at timestamptz)
gateways(id uuid pk, site_id uuid fk, model_version text, last_seen_at timestamptz)
gateway_cameras(gateway_id uuid fk, camera_id uuid fk)
```

## API (principais endpoints)

```
GET    /api/v1/sites
POST   /api/v1/sites
GET    /api/v1/sites/{id}/cameras
POST   /api/v1/cameras
PATCH  /api/v1/cameras/{id}/status
GET    /api/v1/cameras/{id}/validate      -> { "valid": true, "active": true }
POST   /api/v1/gateways
GET    /api/v1/gateways/{id}
```

## Integrações

- Consumido por `event-ingestion-service` (RF04) e `device-fleet-service`
- Nenhuma dependência de saída — é um serviço de cadastro puro

## Critérios de aceite (piloto)

- [ ] Cadastro dos 2 câmeras e 1 gateway do piloto via API
- [ ] Endpoint de validação usado com sucesso pelo `event-ingestion-service`
- [ ] Mudança de status de câmera refletida em consulta em < 1s

## Fora de escopo (piloto)

- Descoberta automática de câmeras na rede (cadastro é manual no piloto)
- Multi-site (piloto tem 1 site, mas o modelo de dados já suporta N)
