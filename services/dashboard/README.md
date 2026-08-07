# dashboard — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/11-dashboard-spec.md](../../specs/11-dashboard-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Stack**: Next.js 16 (App Router) + TypeScript + Tailwind CSS 4, Node 24 LTS
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

Diferente dos demais serviços (Java/Clean Architecture), este é o único frontend
do projeto — não segue `architecture-patterns.md`. A spec (`11-dashboard-spec.md`)
define sua própria convenção de estrutura, seção "Estrutura do projeto".

## Setup local

```bash
npm install
npm run dev      # http://localhost:3000
npm run lint
npm run build
```

Requer os 7 serviços de backend de que depende (`auth-service`,
`camera-management-service`, `analytics-api-service`,
`correlation-enrichment-service`, `alerting-service`, `device-fleet-service`,
`audit-compliance-service`) rodando — mais simples subir tudo via
`docker compose up` na raiz do projeto. Para rodar o dashboard *fora* de
container (`npm run dev` no host) contra esse stack, copie `.env.example` para
`.env.local` — sem isso, os hosts internos (`http://auth-service:8080` etc.)
só resolvem de dentro da rede do Docker Compose.

## Sessão sem HTTPS local

`COOKIE_SECURE=false` (só em `.env.local`/`docker-compose.yml`) desliga o flag
`Secure` do cookie de sessão para funcionar em `http://localhost`. Em produção
isso é obrigatório e nunca deve ser desligado (RNF02 da spec) — exige domínio
+ ACM no ALB primeiro.

## `src/proxy.ts`

Não é `middleware.ts` — Next.js 16 renomeou o arquivo (e a função exportada,
de `middleware` para `proxy`). Um `middleware.ts` esquecido é ignorado
silenciosamente no build, sem erro, e desprotegeria todas as rotas. É aqui que
a sessão é renovada proativamente antes de qualquer página renderizar — ver
spec, seção "Sessão e autenticação".
