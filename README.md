# Sentinel

Plataforma de visão computacional com IA para monitoramento, prevenção de incidentes
e inteligência operacional a partir de câmeras IP.

**Fase atual**: piloto — 1 agência, 2 câmeras IP (VIP 3230), validando arquitetura
antes da expansão para ~20.000 câmeras. Reconhecimento facial está fora de escopo
nesta fase.

## Estrutura do repositório

```
sentinel/
  CLAUDE.md                            instruções de operação para o Claude Code — ler antes de tudo
  specs/                               specs SDD (fonte da verdade de cada serviço)
    00-overview.md                     ler antes de qualquer spec individual
    architecture-patterns.md           Clean Architecture (Java) + estrutura do edge-agent (Python)
    progress.md                        status de implementação de cada serviço
    01-edge-agent-spec.md
    02-camera-management-service-spec.md
    ...
  services/                            código de cada microsserviço
    auth-service/                      Java 25 + Spring Boot 4.1.0 (Clean Architecture)
      src/main/java/com/sentinel/auth/
        domain/ application/ infrastructure/
      pom.xml
    camera-management-service/         idem
    event-ingestion-service/           idem
    media-service/                     idem
    correlation-enrichment-service/    idem
    alerting-service/                  idem
    device-fleet-service/              idem
    analytics-api-service/             idem
    audit-compliance-service/          idem
    edge-agent/                        Python 3.11 + YOLOX (uv, Ruff, mypy)
      src/edge_agent/
        domain/ application/ infrastructure/
      pyproject.toml
  docker-compose.yml                   sobe todos os serviços Java + Postgres + LocalStack localmente
  localstack/init-aws.sh                cria as filas SQS/bucket S3 que os serviços esperam encontrar
  .github/workflows/
    ci.yml                              build + test de cada serviço (path-filtering, roda no PR/push)
    deploy.yml                          esqueleto de deploy ECS Fargate — desabilitado até a infra existir
```

Monorepo, multi-stack: cada serviço tem seu próprio build (Maven para os Java,
uv/pyproject.toml para o `edge-agent`) e seu próprio `Dockerfile`. O único
contrato compartilhado entre as linguagens é o schema de evento definido no
`00-overview.md`.

## Rodando tudo localmente

```bash
docker compose up --build
```

Sobe Postgres, LocalStack (SQS/SNS/S3) e os 9 serviços Java, todos
configurados via variáveis de ambiente no próprio `docker-compose.yml`
(endpoints entre serviços, fila/bucket do LocalStack). O `edge-agent` não
sobe aqui — roda no gateway físico (ver `services/edge-agent/README.md`).

LocalStack está fixado em `localstack/localstack:4` (não `latest`): a partir
de 2026.3.0 a LocalStack passou a exigir `LOCALSTACK_AUTH_TOKEN` mesmo para
SQS/SNS/S3 — `4` é a última série antes dessa mudança, mesma tag já usada
pelos testes de aceitação (Testcontainers) dos serviços Java. AWS IoT e
Athena não são suportados pela LocalStack Community em nenhuma versão
(Pro-only) — `device-fleet-service` e `analytics-api-service` sobem, mas
essas integrações específicas não funcionam neste compose.

## CI/CD

`.github/workflows/ci.yml` builda e testa cada serviço que mudou no
push/PR (path-filtering — não recompila o monorepo inteiro a cada commit).
`.github/workflows/deploy.yml` é um esqueleto desabilitado (só
`workflow_dispatch` manual) até o cluster ECS Fargate, os repositórios ECR e
a IAM role de OIDC existirem — pré-requisitos documentados no cabeçalho do
próprio arquivo.

## Padrões de arquitetura e código

- **Serviços Java**: Clean Architecture (Robert C. Martin) — camadas `domain`,
  `application` (ports + use cases) e `infrastructure`, com a regra de dependência
  apontando sempre para dentro. Convenções de Clean Code aplicadas em todos os
  serviços (nomes que revelam intenção, métodos pequenos, sem números/strings
  mágicos).
- **edge-agent (Python)**: mesma regra de dependência adaptada a idiomas Python
  (`Protocol` como port, `dataclass` como entidade), com o stack de ferramentas
  padrão para projetos novos em 2026 — uv, Ruff, mypy (strict), pytest.

Detalhamento completo, com a árvore de pastas e as regras práticas de cada camada,
em [`specs/architecture-patterns.md`](specs/architecture-patterns.md).

## Arquitetura (resumo)

```
Câmeras IP (RTSP/ONVIF)
  -> edge-agent (Python + YOLOX, roda no gateway local)
  -> MQTT/TLS -> AWS IoT Core
  -> microsserviços Java/Spring Boot (ECS Fargate)
  -> RDS PostgreSQL (dados operacionais) + S3/Athena (dados de eventos)
  -> dashboard (REST/JSON)
```

## Como começar

1. Leia `CLAUDE.md`, `specs/00-overview.md` e `specs/architecture-patterns.md`
2. Confira `specs/progress.md` para saber qual serviço implementar a seguir
3. Ordem de implementação: `auth-service` → `camera-management-service` →
   `event-ingestion-service` → `edge-agent` → `media-service` →
   `correlation-enrichment-service` → `alerting-service` → `device-fleet-service` →
   `analytics-api-service` → `audit-compliance-service`
4. Ao abrir uma sessão do Claude Code para um serviço, use os prompts prontos em
   [`specs/session-prompts.md`](specs/session-prompts.md) — já cobrem
   `auth-service` e `edge-agent`, e trazem um template para os demais serviços Java.
5. Ao terminar/pausar uma sessão, atualize `specs/progress.md`

## Stack

Java 25, Spring Boot 4.1.0, PostgreSQL, AWS (IoT Core, ECS Fargate, S3, Athena, SNS/SQS),
Python 3.11 + YOLOX para o `edge-agent`.
