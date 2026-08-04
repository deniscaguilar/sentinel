# correlation-enrichment-service — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/06-correlation-enrichment-service-spec.md](../../specs/06-correlation-enrichment-service-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Padrões de arquitetura**: [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md)
- **Stack**: Java 25 + Spring Boot 4.1.0
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

Antes de implementar ou alterar qualquer parte deste serviço, leia o overview e
o spec acima — eles são a fonte da verdade sobre requisitos, contrato de API/eventos
e critérios de aceite.

## Estrutura (Clean Architecture)

```
src/main/java/com/sentinel/correlationenrichment/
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
