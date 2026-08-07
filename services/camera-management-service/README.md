# camera-management-service — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/02-camera-management-service-spec.md](../../specs/02-camera-management-service-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Padrões de arquitetura**: [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md)
- **Stack**: Java 25 + Spring Boot 4.1.0
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

Antes de implementar ou alterar qualquer parte deste serviço, leia o overview e
o spec acima — eles são a fonte da verdade sobre requisitos, contrato de API/eventos
e critérios de aceite.

## Estrutura (Clean Architecture)

```
src/main/java/com/sentinel/cameramanagement/
  domain/model/            entidades de negócio, sem dependência de framework
  domain/exception/         exceções de domínio
  application/port/in/      interfaces dos casos de uso
  application/port/out/      interfaces do que o caso de uso precisa (persistência, mensageria)
  application/usecase/        implementação dos casos de uso
  infrastructure/persistence/  entidades JPA + repositórios (implementa port/out)
  infrastructure/web/            controllers REST + DTOs (implementa port/in)
  infrastructure/messaging/       adapters de fila/evento (implementa port/out)
  infrastructure/config/           beans e configuração Spring
```

Ver [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md) para
a regra de dependência completa e as convenções de Clean Code aplicadas.

## Setup local

```bash
mvn spring-boot:run
mvn test
```

## Multi-tenant (leve)

`sites`, `cameras` e `gateways` têm `tenant_id` (ver `specs/progress.md`,
decisão "multi-tenant leve"). Ele é sempre atribuído a partir do claim
`tenant_id` do JWT de quem chama — nunca aceito como campo do request body:

- `POST /api/v1/sites` grava o site com o `tenant_id` do criador.
- `POST /api/v1/cameras` e `POST /api/v1/gateways` verificam que o `site_id`
  informado pertence ao mesmo tenant do chamador (senão, 404 — mesmo
  comportamento de um site inexistente) e denormalizam o `tenant_id` do site
  na câmera/gateway criado.

**Leituras (`GET`) permanecem públicas e não filtradas por tenant nesta
fase** — isolamento por tenant para exibição (ex.: dashboard mostrando só os
sites de um cliente) é responsabilidade da camada de agregação
(`analytics-api-service`/dashboard), que já recebe `tenantId` em
`SiteResponse`/`CameraResponse`/`GatewayResponse` para fazer esse filtro.
Isso é proposital: os dois únicos consumidores de leitura entre serviços hoje
(`event-ingestion-service` em `/cameras/{id}/validate` e
`device-fleet-service` em `/gateways/{id}`) chamam sem JWT, e exigir
autenticação nessas leituras quebraria os dois fluxos sem trazer isolamento
real (todo o resto já é público). Endpoints de atualização (`PUT`/`PATCH`)
também não verificam o tenant do registro afetado, pelo mesmo motivo.
