# platform — infraestrutura AWS completa do piloto

Provisiona tudo que os 9 serviços Java + o `dashboard` (Next.js) precisam
para rodar em produção: VPC, ECS Fargate (cluster + Service Connect + task
definitions/services), ALB público, RDS PostgreSQL, S3, SQS, IAM, EFS
(chaves do `auth-service`), Glue Catalog (Athena) e as regras do AWS IoT
Core Rules Engine. Ver `specs/00-overview.md` para a arquitetura que isto
implementa.

O `dashboard` é provisionado à parte em `dashboard.tf`, fora dos
`for_each`/`local.service_names` genéricos usados pelos 9 serviços Java —
forma diferente o bastante (rota `/*` catch-all no ALB em vez de paths
específicos, health check em `/api/health` em vez de `/actuator/health`,
sem banco/EFS/fila, variáveis de ambiente são URLs dos outros serviços) que
um arquivo à parte ficou mais simples que espalhar condicionais pelo resto
do módulo. Reaproveita a mesma VPC/ALB/cluster/security groups.

## Antes do primeiro apply

1. `infra/terraform/bootstrap` já aplicado (bucket de state remoto existe).
2. Credenciais AWS configuradas (`aws configure` ou variáveis de ambiente) —
   localmente para teste manual, ou via OIDC no `deploy.yml` para CI.
3. `terraform init -backend-config="bucket=<nome-do-bucket>" -backend-config="region=<região>"`

```bash
cd infra/terraform/platform
terraform init -backend-config="bucket=sentinel-terraform-state" -backend-config="region=us-east-1"
terraform plan
terraform apply
```

## Custo — NÃO é coberto pelo Free Tier na maior parte

| Recurso | Free Tier? | Custo estimado (24/7) |
|---|---|---|
| VPC/subnets/route tables/IGW | Sim (sempre grátis) | $0 |
| NAT Gateway | **Não** | ~US$33/mês |
| Application Load Balancer | **Não** | ~US$16-20/mês |
| ECS Fargate (9 serviços Java + dashboard) | **Não** | ~US$90-95/mês (o maior custo) |
| RDS `db.t4g.micro` | Sim, 750h/mês nos primeiros 12 meses | ~$0 (confirme na conta) |
| S3/SQS/SNS/EFS/Logs/Secrets/Glue/Athena/IoT | Majoritariamente coberto ou volume baixo | ~$1-5/mês |

**Total rodando o mês inteiro sem parar: ~US$140-155/mês.** Recomendado:
aplicar só para testar (`apply.sh`), validar o que precisar, e derrubar em
seguida (`destroy.sh`) — algumas horas de teste custam centavos, não o mês
inteiro.

### `apply.sh` / `destroy.sh`

```bash
cd infra/terraform/platform
./apply.sh      # detecta região/bucket de state automaticamente, pede confirmação (sem -auto-approve)
# ... teste o que precisar ...
./destroy.sh    # desliga deletion_protection do RDS antes (senão o destroy falha), depois destroi tudo
```

Nenhum dos dois passa `-auto-approve` por padrão — o próprio `terraform
apply`/`destroy` pede confirmação interativa antes de mexer em infra real.
Buckets S3 e repositórios ECR usam `force_destroy`/`force_delete` (ver
`s3.tf`/`ecr.tf`) para o `destroy.sh` não falhar por conterem objetos/imagens
depois de um teste real.

## O que isto NÃO faz

- **Não builda nem publica imagens Docker** — os 10 repositórios ECR (9
  serviços Java + dashboard) são criados vazios. A primeira vez que aplicar,
  os ECS services vão ficar sem nenhuma task rodando (falha ao puxar
  `:latest`, que ainda não existe) até o primeiro `docker build && docker push`
  (ver `.github/workflows/deploy.yml`). Isso é esperado, não é bug — ordem de
  bootstrap: infra primeiro, imagem depois.
- **Não expõe HTTPS** — o ALB só escuta HTTP (porta 80). Não há domínio
  próprio nem certificado ACM neste piloto; adicionar quando houver um
  domínio (Route53 + ACM + listener 443 + redirect 80→443). Isso bloqueia o
  **login real do dashboard** — cookie de sessão exige `Secure`, que exige
  HTTPS (RNF02 de `specs/11-dashboard-spec.md`). Sem isso, o dashboard sobe
  e responde, mas ninguém consegue manter uma sessão autenticada nele.
- **Não cria usuários de banco por serviço** — todos os 8 serviços que usam
  Postgres compartilham o usuário master do RDS (gerenciado via Secrets
  Manager, `manage_master_user_password`). Isolamento é por schema
  (Flyway/JPA), não por credencial — mesma simplificação já usada em
  desenvolvimento local. Criar usuários por serviço exigiria o provider
  `cyrilgdn/postgresql` conectando direto no RDS (hoje em subnet privada,
  sem acesso de fora da VPC) — fora de escopo deste módulo.
- **Não configura o token de sistema do `audit-compliance-service`**
  (`sentinel.integration.{media-service,event-ingestion-service}.token`) —
  RF03 daquele serviço depende de um JWT que hoje só existe via login
  humano (`auth-service` não tem fluxo de client-credentials, bloqueio
  conhecido em `specs/progress.md`). Configurar manualmente após o apply,
  atualizando a task definition ou usando um Secrets Manager próprio.

## Como as coisas se conectam

- **Chamadas entre serviços** (ex.: `event-ingestion-service` →
  `camera-management-service`) usam **ECS Service Connect** — DNS interno
  por nome curto (`http://camera-management-service:8080`), igual ao
  `docker-compose.yml` local. Não passa pelo ALB.
- **Chamadas externas** (dashboard, Postman, você testando) passam pelo ALB
  público, roteado por path — ver a tabela de rotas em `alb.tf`/`locals.tf`
  (`local.service_meta[*].paths`, replica exatamente os `@RequestMapping`
  de cada Controller).
- **Credenciais AWS dos serviços** vêm da IAM role da própria task (`iam.tf`)
  via `DefaultCredentialsProvider` do AWS SDK — nenhum `access-key-id`/
  `secret-access-key` é passado por variável de ambiente (diferente do
  `docker-compose.yml` local, que precisa das credenciais fake do
  LocalStack).

## image_tag e o papel do `deploy.yml`

`var.image_tag` (default `"latest"`) é fixo nas task definitions geradas por
este módulo — `terraform apply` não muda a cada deploy de código. O fluxo
real é: `terraform apply` garante que a infraestrutura (incluindo a "forma"
da task definition) existe e está correta; o `deploy.yml` builda a imagem
nova, publica em `:latest` e `:$sha`, e chama
`aws ecs update-service --force-new-deployment` para a task pegar a imagem
nova — sem precisar reaplicar Terraform a cada deploy de código. Por isso
`terraform apply` é seguro de rodar toda vez (idempotente): ele nunca muda
sozinho qual imagem está rodando.

## Validado

`terraform fmt`, `init -backend=false` e `validate` limpos. `terraform plan`
com credenciais falsas chega a autenticar contra a AWS real
(`InvalidClientTokenId`), confirmando que toda a configuração é
semanticamente válida — **nunca aplicado contra uma conta AWS real**, sem
acesso a uma em nenhuma das sessões até agora. `dashboard.tf` (adicionado
depois, junto com o resto do dashboard) validado da mesma forma. Revisar o
`plan` com atenção antes do primeiro `apply` real, especialmente:

- `var.rds_instance_class`/`allocated_storage` (custo)
- `var.nat_gateway_count` (1 = sem HA de saída, ver comentário em `network.tf`)
- Nomes dos buckets S3 (`media_bucket_name`/`athena_results_bucket_name`)
  precisam bater exatamente com o que os serviços esperam — são globalmente
  únicos, podem já estar em uso por outra conta.
