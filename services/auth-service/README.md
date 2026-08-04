# auth-service — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/09-auth-service-spec.md](../../specs/09-auth-service-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Padrões de arquitetura**: [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md)
- **Stack**: Java 25 + Spring Boot 4.1.0
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

Antes de implementar ou alterar qualquer parte deste serviço, leia o overview e
o spec acima — eles são a fonte da verdade sobre requisitos, contrato de API/eventos
e critérios de aceite.

## Estrutura (Clean Architecture)

```
src/main/java/com/sentinel/auth/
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

Requer um PostgreSQL local (ver `docker-compose.yml` na raiz) e Docker disponível
para os testes de integração (Testcontainers). O schema `auth` é criado
automaticamente via Flyway (`src/main/resources/db/migration`) na primeira
inicialização — não é necessário rodar migração manualmente.

O par de chaves RSA (RNF02) é gerado automaticamente em `./keys/` na primeira
execução, se os arquivos configurados em `sentinel.auth.jwt.*-key-path` não
existirem. Isso é conveniente para desenvolvimento/piloto (instância única),
mas em produção as chaves devem ser persistentes e fornecidas via configuração
— não geradas a cada deploy.

## Bootstrap do primeiro usuário admin

Todos os endpoints de `/api/v1/users` exigem role `admin` (RF04), então não há
como criar o primeiro usuário via API — é necessário inserir manualmente no
banco. Gere um hash bcrypt (ex.: via `htpasswd -bnBC 10 "" 'senha' | tr -d ':\n'`
ou qualquer utilitário bcrypt) e insira diretamente:

```sql
INSERT INTO auth.users (id, email, password_hash, role, active, created_at)
VALUES (gen_random_uuid(), 'admin@sentinel.local', '<hash-bcrypt>', 'ADMIN', true, now());
```

Este é o único usuário que precisa ser criado assim — os demais podem ser
criados pelo próprio admin via `POST /api/v1/users`.
