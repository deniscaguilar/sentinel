# Spec: dashboard

> Ler `00-overview.md` antes deste spec. Diferente dos demais, este serviço não é
> Java/Clean Architecture — é um frontend Next.js/TypeScript, então este spec define
> sua própria convenção de estrutura (não há equivalente em `architecture-patterns.md`).

## Metadados

- **Stack**: Next.js (App Router) + TypeScript. Confirmar na primeira sessão de
  implementação a versão estável atual do Next.js e do Node LTS antes de gerar
  código (mesma regra de `CLAUDE.md` para Spring Boot/Java — este é o primeiro
  serviço não-Java do projeto, então nada aqui pode ser assumido de memória)
- **Camada**: Frontend (ECS Fargate, atrás do mesmo ALB dos demais serviços)
- **Tipo**: Aplicação web autenticada (server-rendered + interatividade client-side pontual)
- **Depende de**: `auth-service` (login), `camera-management-service`,
  `analytics-api-service`, `correlation-enrichment-service`, `alerting-service`,
  `device-fleet-service`, `audit-compliance-service`. Não chama `media-service` nem
  `event-ingestion-service` diretamente (mídia chega via `mediaViewUrl` já resolvido
  pelo `analytics-api-service`; ingestão é exclusiva do `edge-agent`)

## Contexto de negócio

Primeira interface humana da plataforma. Mostra, por câmera, os eventos que geraram
match conforme as regras de correlação (RF06 do `correlation-enrichment-service`) e
os alertas disparados a partir deles, além de telas administrativas (cadastro de
sites/câmeras/gateways, regras, usuários) e de conformidade (trilha de auditoria).
Construído **depois** da adição de multi-tenant leve (`specs/progress.md`,
06/08/2026) — todo usuário autenticado pertence a um `tenant_id`, e este spec já
assume esse modelo, mesmo o piloto operando com um único tenant/site.

## Arquitetura

### Padrão: Server Components + Server Actions, sem proxy genérico

O dashboard roda como uma task ECS no mesmo cluster dos 9 serviços Java, e enxerga
os outros serviços pelo mesmo DNS interno via ECS Service Connect que eles já usam
entre si (`http://camera-management-service:8080`, etc. — mesmo esquema de nomes
usado em `docker-compose.yml` local, então não há diferença de configuração entre
ambientes além da variável de ambiente com o host).

- **Leitura inicial de página** → React Server Components chamam os serviços de
  backend diretamente, server-side, lendo o token de sessão do cookie httpOnly.
  Não existe uma camada de proxy HTTP genérica no meio — é uma chamada de função
  (`fetch`) dentro do próprio processo do servidor Next.js.
- **Mutações** (criar site, reconhecer alerta, mudar role de usuário, atualizar
  regra) → Server Actions, mesma lógica de autenticação, seguidas de
  `revalidatePath`.
- **Interatividade client-side que precisa de novas chamadas sem reload** (telemetria
  de fleet atualizando sozinha, progresso de consulta histórica) → um punhado de
  Route Handlers finos (`app/api/dashboard/**`), só onde Server Actions não servem
  (polling iniciado pelo cliente).
- Toda essa lógica de "chamar serviço X com o token da sessão, renovando se
  expirado" fica centralizada em `lib/api/<servico>.ts` — um módulo por serviço de
  backend, nunca chamado do browser diretamente.

**Por que não expor as APIs direto ao browser** (opção descartada): o ALB já roteia
`/api/v1/*` para cada serviço Java por path (`infra/terraform/platform/locals.tf`),
então tecnicamente o browser poderia chamar cada serviço direto. Mas isso exigiria
guardar o JWT em local acessível a JavaScript (localStorage ou cookie não-httpOnly),
expondo-o a roubo via XSS — inaceitável numa plataforma de segurança. Com Server
Components/Actions, o JWT nunca sai do processo do servidor Next.js.

### Sessão e autenticação

- Login: página `/login` com Server Action que chama
  `POST /api/v1/auth/login` no `auth-service` e, em caso de sucesso, grava dois
  cookies **httpOnly, Secure, SameSite=Lax**: `sentinel_at` (access token) e
  `sentinel_rt` (refresh token). Nenhum dos dois é lido por JavaScript no browser.
- Renovação de sessão é **proativa**, via `src/proxy.ts` (Next.js 16 renomeou
  `middleware.ts` para `proxy.ts` — um `middleware.ts` esquecido é ignorado
  silenciosamente no build, sem erro, e desprotegeria todas as rotas; conferir
  isso é obrigatório antes de mexer nesse arquivo). A cada requisição, o proxy
  decodifica o `exp` de `sentinel_at`; se estiver expirado ou a <30s de
  expirar, chama `POST /api/v1/auth/refresh` com `sentinel_rt` e regrava os
  dois cookies na resposta **antes** da página renderizar — por isso Server
  Components nunca precisam lidar com um 401 no caminho feliz. Os módulos de
  `lib/api/*.ts` ainda tentam um refresh reativo (mesma chamada) como rede de
  segurança se um 401 escapar mesmo assim (ex.: token revogado entre o proxy e
  o backend); nesse caso, se chamados de dentro de um Server Component (que
  não pode escrever cookie durante o render), o retry usa o token novo só em
  memória para aquela requisição — a próxima navegação já pega o cookie
  reescrito pelo proxy.
- Logout: Server Action chama `POST /api/v1/auth/logout` (revoga o refresh token
  no `auth-service`) e apaga os dois cookies.
- **HTTPS é pré-requisito** antes de expor login em produção — cookies `Secure`
  não são gravados em HTTP puro. O ALB do piloto hoje só escuta porta 80
  (`infra/terraform/platform/README.md`, seção "O que isto NÃO faz") — configurar
  domínio + ACM + listener 443 é bloqueador para este serviço, não apenas
  recomendação (ver Requisitos não funcionais).
- Claims do JWT relevantes para a UI: `sub` (user id), `role`
  (`ADMIN`/`OPERADOR`/`VISUALIZADOR`), `tenant_id`. Decodificados server-side
  (o payload de um JWT não é criptografado, só assinado — decodificar para ler
  claims não exige a chave pública; a assinatura já foi validada pelo backend ao
  aceitar a requisição anterior de login/refresh) para popular o contexto de
  usuário da sessão (nome exibido, role para gating de UI, tenant para os guards
  abaixo). Sem chamada de rede extra.

### Isolamento por tenant nos serviços que ainda não o conhecem

Só `auth-service` e `camera-management-service` ganharam `tenant_id` na sessão de
06/08/2026 (`specs/progress.md`). `analytics-api-service`, `correlation-enrichment-service`,
`alerting-service` e `device-fleet-service` continuam recebendo `site_id`/`gateway_id`
como parâmetro solto, sem validar a quem pertence — irrelevante hoje (1 tenant, 1
site no piloto), mas o dashboard é o primeiro lugar onde isso passa a importar de
verdade (é a porta de entrada para múltiplos tenants no futuro).

**Decisão**: o reforço fica inteiramente em `lib/api/*.ts`, sem tocar os 5 serviços
já testados. Um guard único, `assertSiteBelongsToTenant(siteId, tenantId)` (e o
equivalente `assertGatewayBelongsToTenant`), busca a lista de sites do tenant via
`GET /api/v1/sites` do `camera-management-service` (que devolve todos os sites,
mas cada um já traz `tenantId` — ver spec 02) e filtra localmente; todo helper de
`lib/api/analytics.ts`, `lib/api/alerts.ts`, `lib/api/incidents.ts` e
`lib/api/fleet.ts` que recebe `siteId`/`gatewayId` chama o guard antes de repassar
ao backend, lançando 403 se não pertencer ao tenant da sessão. Resultado
(short-lived, por requisição) é cacheado em memória do processo por alguns segundos
para não bater em `camera-management-service` a cada chamada da mesma página.

## Modelo de autorização (gating de UI)

Reflete exatamente as roles já aplicadas no backend (`SecurityConfig` de cada
serviço) — a UI nunca deve oferecer uma ação que o backend vai rejeitar, mas o
backend continua sendo a fonte de verdade (a UI esconder um botão não substitui a
checagem de role no servidor).

| Ação | VISUALIZADOR | OPERADOR | ADMIN |
|---|---|---|---|
| Ver overview, câmeras, incidentes, alertas, relatórios, fleet, regras cadastradas | sim | sim | sim |
| Reconhecer alerta | não | sim | sim |
| Criar/editar site, câmera, gateway | não | sim | sim |
| Disparar rollout de modelo | não | sim | sim |
| Editar regra de correlação / notificação | não | sim | sim |
| Ver trilha de auditoria | não | não | sim |
| Gerenciar usuários (criar, mudar role) | não | não | sim |

## Telas

### 1. Login (`/login`)

Formulário e-mail/senha. Sem indicação de "esqueci minha senha" (fora de escopo —
`auth-service` não tem esse fluxo, RF04 do spec 09). Erro de credencial inválida
mostra mensagem genérica (não revela se o e-mail existe).

### 2. Overview (`/`)

Tela inicial pós-login. Seletor de site no topo (dropdown; pré-selecionado no
único site do tenant enquanto o piloto tiver 1 site só — não escondido, porque o
componente já precisa existir para quando houver mais de um). Abaixo:

- Cards de indicador (`GET /api/v1/analytics/summary`): total de incidentes no
  período, quebra por tipo (`incidentsByType`) e por status (`incidentsByStatus`),
  total de alertas.
- Grid de câmeras do site (`GET /api/v1/sites/{id}/cameras`): um card por câmera
  com status (`ATIVA`/`INATIVA`/`MANUTENCAO`, cor por status) e a contagem de
  incidentes recentes daquela câmera (derivada de
  `GET /api/v1/analytics/incidents/recent?site_id=` filtrando por `cameraId` no
  servidor). Clicar num card leva à tela de detalhe da câmera.

### 3. Detalhe da câmera (`/cameras/[id]`)

- Metadados da câmera (`GET /api/v1/cameras/{id}`: modelo, RTSP, status, zonas).
- Gráfico de série temporal de fluxo de pessoas
  (`GET /api/v1/analytics/people-flow?site_id=&camera_id=&from=&to=`) com seletor
  de período.
- Histórico de mudança de status (`GET /api/v1/cameras/{id}/status-history`, RF05
  do spec 02).
- Lista de incidentes daquela câmera (mesma fonte da Overview, filtrada por
  `cameraId`), cada um com link de mídia quando `mediaViewUrl` não for nulo.

### 4. Incidentes / matches (`/incidents`)

Feed paginado de `GET /api/v1/incidents` (`correlation-enrichment-service`),
filtrável por status/período (não por câmera diretamente no backend — filtro por
câmera aplicado no servidor Next.js sobre o resultado, já que o endpoint só aceita
`site_id`/`status`/`from`/`to`; ver gap correspondente na seção seguinte). Clicar
num incidente abre o detalhe (`GET /api/v1/incidents/{id}`, mostra
`eventIds` correlacionados) com o link de mídia quando existir (via
`analytics-api-service`, não direto ao `media-service`).

### 5. Alertas (`/alerts`)

Lista paginada de `GET /api/v1/alerts` (`alerting-service`), filtrável por status
e período. Botão "Reconhecer" (`PATCH /api/v1/alerts/{id}/acknowledge`) visível só
para ADMIN/OPERADOR — registra `acknowledgedBy`/`acknowledgedAt`.

### 6. Fleet health (`/fleet`)

- Cards de status agregado do site selecionado
  (`GET /api/v1/fleet/status?site_id=`: online/delayed/offline/total — o
  parâmetro `site_id` foi adicionado em 06/08/2026 justamente para o dashboard;
  antes só existia a agregação global, que misturaria a frota de outros
  tenants assim que houver mais de um, ver `specs/progress.md`).
- Lista de gateways do site com link para telemetria detalhada
  (`GET /api/v1/fleet/gateways/{id}/telemetry`: heartbeats recentes, versão do
  modelo, último heartbeat).
- Para ADMIN/OPERADOR: formulário de rollout de modelo
  (`POST /api/v1/fleet/rollouts` com `targetModelVersion` + lista de gateways) e
  consulta de status de um rollout (`GET /api/v1/fleet/rollouts/{id}`).

### 7. Administração — Sites, câmeras e gateways (`/admin/sites`)

CRUD completo sobre `camera-management-service` (`POST`/`PUT`/`PATCH` em
`/api/v1/sites`, `/api/v1/cameras`, `/api/v1/gateways`), visível para
ADMIN/OPERADOR. Formulário de criação de site não pede tenant (atribuído
automaticamente pelo backend a partir do JWT — RF do spec 02, decisão de
06/08/2026); formulário de câmera/gateway exige selecionar o site (já filtrado à
lista de sites do próprio tenant).

### 8. Administração — Regras (`/admin/rules`)

- Lista o estado efetivo das regras de correlação para os 6 `event_type`
  conhecidos (`GET /api/v1/rules`, adicionado em 06/08/2026 —
  `correlation-enrichment-service` já preenchia isso internamente com defaults
  via `RuleConfig.defaults`, só faltava expor; ver `specs/progress.md`) com
  formulário de atualização por tipo (`PATCH /api/v1/rules/{event_type}`: janela
  de dedup, contagem mínima, campo/valor mínimo de metadata — substitui a regra
  inteira, sem merge parcial).
- Lista os destinatários de notificação já cadastrados para o site selecionado
  (`GET /api/v1/notification-rules?site_id=`, também adicionado em 06/08/2026)
  com formulário de cadastro de um novo (`POST /api/v1/notification-rules`:
  site, tipo de incidente, canal, lista de destinatários). Sem edição/remoção de
  um destinatário existente nesta fase — só listar e adicionar (consistente com
  o restante do serviço, que também não tem `PUT`/`DELETE` para isso).

Visível para ADMIN/OPERADOR (leitura também liberada a VISUALIZADOR, mesmo
critério de `READ_ROLES` dos dois serviços).

### 9. Administração — Usuários (`/admin/users`)

CRUD sobre `auth-service` (`GET`/`POST /api/v1/users`,
`PATCH /api/v1/users/{id}/role`), visível só para ADMIN. Já escopado por tenant
pelo próprio backend (sessão de 06/08/2026) — a tela não precisa de nenhum guard
extra.

### 10. Relatórios (`/reports`)

- Intervalo de datas + exportação CSV (`GET /api/v1/analytics/export?...&format=csv`),
  download direto.
- Para intervalos fora da retenção "quente" (ver RNF01 do spec 08): fluxo
  assíncrono via `POST /api/v1/analytics/historical/query` (inicia) +
  polling em `GET /api/v1/analytics/historical/query/{id}` (Route Handler +
  `useEffect` no client, não Server Action — é exatamente o caso de "cliente
  precisa repetir uma chamada sem reload" descrito na arquitetura). UI mostra
  estado "processando relatório", nunca trava esperando síncrono (RNF01 do spec 08
  já exige isso do backend; a UI precisa respeitar o mesmo contrato).

### 11. Auditoria (`/admin/audit`)

Busca paginada em `GET /api/v1/audit/log` (`audit-compliance-service`),
filtrável por ator/ação/período. Visível só para ADMIN.

## Requisitos funcionais

- RF01: Login/logout via `auth-service`, sessão em cookies httpOnly com renovação
  automática de access token expirado (refresh transparente, sem derrubar o
  usuário no meio de uma ação)
- RF02: Overview com indicadores agregados e grid de câmeras do site selecionado
- RF03: Detalhe de câmera com série temporal de fluxo, histórico de status e
  incidentes daquela câmera
- RF04: Feed de incidentes com link de mídia quando disponível
- RF05: Lista de alertas com reconhecimento (ADMIN/OPERADOR)
- RF06: Fleet health com telemetria por gateway e disparo de rollout de modelo
  (ADMIN/OPERADOR)
- RF07: Administração de sites/câmeras/gateways (ADMIN/OPERADOR), com tenant
  atribuído automaticamente pelo backend
- RF08: Visualização e edição de regras de correlação e destinatários de
  notificação — leitura para todas as roles, escrita para ADMIN/OPERADOR
- RF09: Administração de usuários do próprio tenant (ADMIN)
- RF10: Relatórios com exportação CSV e consulta histórica assíncrona
- RF11: Consulta de trilha de auditoria (ADMIN)
- RF12: Todo `site_id`/`gateway_id` usado para consultar
  `analytics-api-service`/`correlation-enrichment-service`/`alerting-service`/
  `device-fleet-service` é validado contra o tenant da sessão antes de a chamada
  sair do servidor Next.js (ver "Isolamento por tenant" acima)

## Requisitos não funcionais

- RNF01: JWT nunca acessível a JavaScript no browser (cookies httpOnly, sem
  `localStorage`/`sessionStorage` para tokens)
- RNF02: HTTPS obrigatório antes de qualquer ambiente com login real — cookies
  `Secure` exigem TLS; ALB do piloto precisa de domínio + ACM + listener 443
  (bloqueador, ver `infra/terraform/platform/README.md`)
- RNF03: Sem CORS — dashboard e todas as chamadas de API acontecem server-side
  (Service Connect, dentro da VPC) ou do mesmo host que serve o HTML (cookies),
  nunca cross-origin a partir do browser
- RNF04: Toda ação que o backend rejeitaria por role (ver tabela de autorização)
  fica oculta ou desabilitada na UI para a role atual — não elimina a checagem do
  backend, só evita UX de clicar e levar 403
- RNF05: Consultas históricas (RF10) nunca bloqueiam a UI de forma síncrona —
  sempre polling com indicador de progresso, consistente com RNF01 do spec 08
- RNF06: Acessibilidade básica (labels em formulários, contraste mínimo AA,
  navegação por teclado nos formulários administrativos) — sem auditoria formal
  no piloto, mas não pode ser ignorado por padrão

## Estrutura do projeto

```
dashboard/
  app/
    (auth)/login/            página de login (Server Action de submit)
    (dashboard)/              rotas autenticadas, layout com nav + seletor de site
      page.tsx                 Overview
      cameras/[id]/             Detalhe de câmera
      incidents/                Feed de incidentes
      alerts/                    Alertas
      fleet/                      Fleet health
      admin/sites|rules|users|audit/  Telas administrativas
    api/dashboard/               Route Handlers finos (polling — ver Arquitetura)
  lib/
    session.ts                  Leitura/escrita dos cookies httpOnly, decode de claims
    api/
      auth.ts                    login/refresh/logout/users
      cameras.ts                  sites/cameras/gateways
      analytics.ts                 summary/people-flow/incidents-recent/export/historical
      incidents.ts                   incidents list/detail (correlation-enrichment-service)
      alerts.ts                       alerts/notification-rules (alerting-service)
      fleet.ts                         fleet status/telemetry/rollouts (device-fleet-service)
      audit.ts                          audit log (audit-compliance-service)
      tenant-guard.ts                    assertSiteBelongsToTenant / assertGatewayBelongsToTenant
  components/                    componentes de UI compartilhados
  Dockerfile
```

## Deploy

Implementado em 07/08/2026 (ver `specs/progress.md`) — status real, não mais
plano:

- Dockerfile multi-stage: build com `next build` (`output: "standalone"`),
  runtime em `node:24-alpine`, usuário não-root — mesmo padrão dos
  Dockerfiles dos 9 serviços Java (`services/*/Dockerfile`)
- `infra/terraform/platform/dashboard.tf` (arquivo à parte, não
  `service_meta`/`locals.tf`): o dashboard não entra nos `for_each` genéricos
  usados pelos 9 serviços Java — forma diferente o bastante (rota `/*`
  catch-all no ALB com prioridade calculada como
  `max(prioridades existentes) + 1`, health check em `/api/health`, sem
  banco/EFS/fila, variáveis de ambiente são URLs dos outros serviços em vez
  de config Spring) que um arquivo próprio ficou mais simples que
  condicionais espalhados. Reaproveita VPC/ALB/cluster/security groups já
  existentes. ECR repo, task role (vazia — dashboard não chama API da AWS),
  task definition, target group e ECS service próprios.
- Variáveis de ambiente: `AUTH_SERVICE_URL`, `CAMERA_MANAGEMENT_SERVICE_URL`
  etc. (sem prefixo `SENTINEL_`/relaxed binding, que é convenção do Spring;
  Next.js lê `process.env` direto), apontando para
  `http://<serviço>:8080` via Service Connect. `COOKIE_SECURE` não é setado
  em produção (default do código é `true`, exigido por RNF02) — só
  `docker-compose.yml` local (sem TLS) sobrescreve para `"false"`.
- `dashboard` incluído em `.github/workflows/ci.yml` (job `test-dashboard`:
  `npm ci`/`lint`/`build`; incluído na matriz existente de `docker-build`) e
  em `.github/workflows/deploy.yml` (path-filter, `ALL_SERVICES`,
  `workflow_dispatch` choice — o job `build-and-deploy` já era genérico o
  bastante para não precisar de nenhuma mudança de lógica, só passou a
  reconhecer mais um nome de serviço).
- **Ainda bloqueado por RNF02** (HTTPS/ACM) mesmo com a infra pronta —
  `terraform apply` sobe o dashboard normalmente, mas login real com sessão
  persistente só funciona depois de domínio + ACM + listener 443 no ALB.

## Critérios de aceite (piloto)

- [ ] Login funcional contra o `auth-service` real, sessão persistindo entre
      navegações e sobrevivendo à expiração do access token (refresh transparente)
- [ ] Overview exibe as 2 câmeras do piloto com status e indicadores reais
- [ ] Um incidente gerado pelo `edge-agent` no piloto aparece no feed de
      incidentes e, quando tiver mídia associada, o link abre a imagem/clipe
- [ ] Reconhecimento de alerta funcional (ADMIN/OPERADOR) e bloqueado para
      VISUALIZADOR (testado via UI e confirmando que o backend também rejeitaria)
- [ ] Exportação CSV de um intervalo do piloto funcional
- [ ] Cadastro de um novo site/câmera pela UI reflete corretamente o tenant do
      usuário logado (verificado no banco, não só na resposta da API)

## Fora de escopo (piloto)

- Múltiplos tenants de verdade na UI (seletor de tenant) — pilar de backend já
  existe (`tenant_id`), mas com 1 tenant só não há o que selecionar ainda
- Notificações em tempo real via WebSocket/SSE — piloto usa polling pontual
  (fleet, consulta histórica), sem push
- App mobile nativo
- Dashboards customizáveis pelo usuário (widgets fixos, como já definido em
  `08-analytics-api-service-spec.md`)
- Internacionalização (i18n) — consistente com `00-overview.md`
- "Esqueci minha senha" — não existe no `auth-service` (RF04 do spec 09 não
  cobre isso)
- Edição/remoção de um destinatário de notificação já cadastrado (Tela 8) — só
  listar e adicionar, mesma limitação do `alerting-service` (sem `PUT`/`DELETE`
  em `/api/v1/notification-rules`)
