# bootstrap — backend remoto do Terraform

Cria o bucket S3 que guarda o state remoto de `infra/terraform/platform`
(state local não funciona rodando via GitHub Actions — cada run começa do
zero, sem o state da execução anterior). Único módulo deste repositório que
usa state **local** — problema do ovo-e-galinha: não dá para guardar o state
do backend dentro do backend que ele mesmo cria.

Roda **uma única vez por conta/ambiente**, não a cada deploy.

## Uso

```bash
cd infra/terraform/bootstrap
terraform init
terraform apply
terraform output backend_config_snippet
```

Copie o resultado do último comando para as variáveis de repositório do
GitHub (`vars.TF_STATE_BUCKET`, ver `.github/workflows/deploy.yml`) e, se for
rodar `infra/terraform/platform` localmente, para o `terraform init
-backend-config=...` daquele módulo.

## Não validado contra uma conta AWS real

`terraform fmt`/`init`/`validate` rodados localmente e limpos — nunca
aplicado contra uma conta AWS real nesta sessão (sem acesso a uma).

## Locking sem DynamoDB

Usa o locking nativo do backend `s3` (`use_lockfile = true`, estável desde o
Terraform 1.11) em vez de uma tabela DynamoDB — o locking via DynamoDB está
**deprecated** desde essa versão. Não crie uma tabela DynamoDB para isso.
