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
    dashboard/                         Next.js 16 + TypeScript (único frontend do projeto)
      src/app/ src/lib/ src/components/
      package.json
  docker-compose.yml                   sobe todos os serviços Java + o dashboard + Postgres + LocalStack localmente
  localstack/init-aws.sh                cria as filas SQS/bucket S3 que os serviços esperam encontrar
  .github/workflows/
    ci.yml                              build + test de cada serviço + validação da IaC (path-filtering, roda no PR/push)
    deploy.yml                          terraform apply + deploy ECS Fargate (push na main ou workflow_dispatch)
  infra/terraform/
    bootstrap/                          bucket S3 de state remoto (aplicado uma única vez)
    github-oidc/                        OIDC provider + IAM role que o deploy.yml assume (aplicado uma única vez)
    platform/                           VPC/ECS/RDS/ALB/S3/SQS/IAM/EFS/IoT — toda a infra AWS do piloto
```

Monorepo, multi-stack: cada serviço tem seu próprio build (Maven para os Java,
uv/pyproject.toml para o `edge-agent`) e seu próprio `Dockerfile`. O único
contrato compartilhado entre as linguagens é o schema de evento definido no
`00-overview.md`.

## Rodando tudo localmente

```bash
docker compose up --build
```

Sobe Postgres, LocalStack (SQS/SNS/S3), os 9 serviços Java e o `dashboard`
(`http://localhost:3000`), todos configurados via variáveis de ambiente no
próprio `docker-compose.yml` (endpoints entre serviços, fila/bucket do
LocalStack). O `edge-agent` não sobe aqui — roda no gateway físico (ver
`services/edge-agent/README.md`).

Bootstrap do primeiro tenant/admin do `dashboard` é manual via SQL — ver
`services/auth-service/README.md`, seção "Bootstrap do primeiro tenant e
usuário admin".

LocalStack está fixado em `localstack/localstack:4` (não `latest`): a partir
de 2026.3.0 a LocalStack passou a exigir `LOCALSTACK_AUTH_TOKEN` mesmo para
SQS/SNS/S3 — `4` é a última série antes dessa mudança, mesma tag já usada
pelos testes de aceitação (Testcontainers) dos serviços Java. AWS IoT e
Athena não são suportados pela LocalStack Community em nenhuma versão
(Pro-only) — `device-fleet-service` e `analytics-api-service` sobem, mas
essas integrações específicas não funcionam neste compose.

## CI/CD

`.github/workflows/ci.yml` builda e testa cada serviço que mudou no
push/PR (path-filtering — não recompila o monorepo inteiro a cada commit) e
valida a IaC (`terraform fmt`/`validate`, sem credenciais reais).

`.github/workflows/deploy.yml` roda `terraform apply` de verdade
(`infra/terraform/platform`) e implanta cada serviço que mudou a cada push
na `main` (9 serviços Java + `dashboard`), ou um serviço específico (ou
`all`) via `workflow_dispatch` manual — ver o cabeçalho do próprio arquivo
para os pré-requisitos de conta AWS (IAM role de OIDC, bucket de state do
`infra/terraform/bootstrap`, variáveis de repositório) antes do primeiro run
real.

## Infraestrutura (Terraform)

`infra/terraform/bootstrap/` cria o bucket S3 de state remoto (roda uma
única vez). `infra/terraform/platform/` provisiona toda a infraestrutura
AWS do piloto — VPC, ECS Fargate (Service Connect entre serviços), ALB
público, RDS Postgres, S3, SQS, IAM, EFS e as regras do AWS IoT Core. Ver
`infra/terraform/platform/README.md` para detalhes, limitações e o que
ainda precisa de configuração manual.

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
  -> dashboard (Next.js, chama os serviços server-side; browser só fala com o dashboard)
```

## Como começar

1. Leia `CLAUDE.md`, `specs/00-overview.md` e `specs/architecture-patterns.md`
2. Confira `specs/progress.md` para saber qual serviço implementar a seguir
3. Ordem de implementação: `auth-service` → `camera-management-service` →
   `event-ingestion-service` → `edge-agent` → `media-service` →
   `correlation-enrichment-service` → `alerting-service` → `device-fleet-service` →
   `analytics-api-service` → `audit-compliance-service` → `dashboard`
4. Ao abrir uma sessão do Claude Code para um serviço, use os prompts prontos em
   [`specs/session-prompts.md`](specs/session-prompts.md) — já cobrem
   `auth-service` e `edge-agent`, e trazem um template para os demais serviços Java.
5. Ao terminar/pausar uma sessão, atualize `specs/progress.md`

## Stack

Java 25, Spring Boot 4.1.0, PostgreSQL, AWS (IoT Core, ECS Fargate, S3, Athena, SNS/SQS),
Python 3.11 + YOLOX para o `edge-agent`, Next.js 16 + TypeScript + Node 24 LTS
para o `dashboard`.
