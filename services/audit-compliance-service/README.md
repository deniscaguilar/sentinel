# audit-compliance-service — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/10-audit-compliance-service-spec.md](../../specs/10-audit-compliance-service-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Padrões de arquitetura**: [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md)
- **Stack**: Java 25 + Spring Boot 4.1.0
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

Antes de implementar ou alterar qualquer parte deste serviço, leia o overview e
o spec acima — eles são a fonte da verdade sobre requisitos, contrato de API/eventos
e critérios de aceite.

## Estrutura (Clean Architecture)

```
src/main/java/com/sentinel/auditcompliance/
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

## Notas desta implementação

- RF01: consome eventos de auditoria da fila SQS `audit-inbound`. Contrato da
  mensagem definido nesta sessão (nenhum outro serviço deste projeto publica
  nela ainda — ver `specs/progress.md`, Log de decisões e Bloqueios
  conhecidos): `{actor_user_id?, action, resource_type, resource_id?,
  details?, occurred_at}`.
- RF03/RF04: aciona retenção no media-service e no event-ingestion-service via
  um contrato HTTP também definido nesta sessão (`GET
  /api/v1/{media|events}/retention-inventory`, `DELETE
  /api/v1/{media|events}/retention?olderThan=`) — **nenhum dos dois endpoints
  existe ainda no lado daqueles serviços**; uma sessão futura em cada um
  precisa implementá-los para o job de retenção funcionar de ponta a ponta.
  As chamadas usam um token de sistema (`sentinel.integration.*.token`) em vez
  do padrão "on behalf of" do analytics-api-service, pois o job roda em
  background, sem requisição de usuário para propagar.
- Toda a API (`/api/v1/audit/**`) exige role `ADMIN` — mais restritivo que o
  padrão ADMIN/OPERADOR/VISUALIZADOR dos demais serviços, dado que a trilha de
  auditoria é o artefato de conformidade do piloto.
