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

## Multi-tenant (leve)

Cada usuário pertence a um `tenant_id` (RF04 estendido — ver
`specs/progress.md`, decisão "multi-tenant leve"). O JWT emitido no login
carrega o claim `tenant_id`, e todos os endpoints de `/api/v1/users` operam
apenas sobre usuários do tenant do chamador (`AuthenticatedUser.current()`,
extraído do próprio JWT — nunca aceito como parâmetro do cliente). Não há
CRUD de tenant nesta fase: a tabela `auth.tenants` existe só para dar
nome/identidade ao id (sem FK enforced a partir de `auth.users`) e é
populada manualmente, junto com o bootstrap do primeiro admin abaixo.

## Bootstrap do primeiro tenant e usuário admin

Todos os endpoints de `/api/v1/users` exigem role `admin` (RF04), então não há
como criar o primeiro usuário via API — é necessário inserir manualmente no
banco, junto com o tenant ao qual ele pertence. Gere um hash bcrypt (ex.: via
`htpasswd -bnBC 10 "" 'senha' | tr -d ':\n'` ou qualquer utilitário bcrypt) e
insira diretamente:

```sql
INSERT INTO auth.tenants (id, name, created_at)
VALUES ('11111111-1111-1111-1111-111111111111', 'Cliente Piloto', now());

INSERT INTO auth.users (id, email, password_hash, role, active, created_at, tenant_id)
VALUES (gen_random_uuid(), 'admin@sentinel.local', '<hash-bcrypt>', 'ADMIN', true, now(),
        '11111111-1111-1111-1111-111111111111');
```

Este é o único usuário (e tenant) que precisa ser criado assim — os demais
usuários do mesmo tenant podem ser criados pelo próprio admin via
`POST /api/v1/users`. Um segundo cliente é outro par tenant+admin inserido do
mesmo jeito, com outro `id` de tenant.
