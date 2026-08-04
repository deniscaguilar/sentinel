# Instruções para o Claude Code — Sentinel

Leia isto antes de qualquer sessão de implementação neste repositório.

## Ordem de leitura obrigatória, antes de escrever código

1. `specs/00-overview.md` — contexto do projeto e convenções compartilhadas
2. `specs/architecture-patterns.md` — Clean Architecture (Java) e estrutura do
   `edge-agent` (Python), regra de dependência entre camadas
3. `specs/NN-<servico>-spec.md` — spec do serviço específico da sessão
4. `specs/progress.md` — status atual, para não reimplementar algo já feito

## Atenção crítica: versões da stack (verificar só na primeira sessão de cada serviço)

Este projeto usa **Java 25 + Spring Boot 4.1.0** nos serviços Java e **Python 3.11**
no `edge-agent`. Essas são versões relativamente recentes — **na primeira sessão de
implementação de cada serviço** (quando o status dele em `specs/progress.md` ainda
está `não iniciado`), busque e confirme a documentação atual do Spring Boot 4.1.0 e
as mudanças de Java 25 antes de gerar código, em vez de assumir que padrões do
Spring Boot 3.x/Java 21 se aplicam sem alteração. Pontos que costumam mudar entre
major versions do Spring Boot:

- Nomes de starters e auto-configuration
- Estilo de configuração de segurança (`SecurityFilterChain`, beans de
  `PasswordEncoder`, etc.)
- Propriedades de configuração renomeadas ou removidas
- Baseline mínima de Java exigida e uso de features novas da linguagem (Java 25
  já suporta virtual threads estáveis, pattern matching mais maduro, etc. — vale
  avaliar onde isso melhora o código, não usar por padrão sem necessidade)

Se a documentação oficial não estiver clara ou parecer desatualizada em relação ao
que você já sabe, **prefira buscar a release note oficial do Spring Boot 4.1.0**
(spring.io) e do Java 25 (openjdk.org) a assumir.

**Sessões seguintes do mesmo serviço não precisam repetir essa verificação** — ao
concluir a primeira sessão de um serviço, registre em `specs/progress.md` (coluna
"Docs verificadas") que a checagem já foi feita, com a versão confirmada e a data.
Sessões futuras daquele serviço leem essa marcação e pulam direto para a
implementação, a menos que surja dúvida pontual sobre uma API específica.

O mesmo vale para o `edge-agent`: na primeira sessão, confirme se
`opencv-python-headless`, `boto3`, `paho-mqtt` e a versão do YOLOX no
`pyproject.toml` ainda são as versões estáveis atuais, e registre em
`specs/progress.md` do mesmo jeito.

## Dependências já adicionadas nos `pom.xml`

Cada serviço já tem no `pom.xml` as dependências que o respectivo spec deixa
evidentes como necessárias (AWS SDK v2 para SQS/SNS/S3/IoT/Athena conforme o
serviço, JWT no `auth-service`). As versões estão fixadas via BOM
(`software.amazon.awssdk:bom`) onde aplicável — confirme se a versão do BOM ainda
é a mais recente estável antes de rodar `mvn install` pela primeira vez em cada
serviço; ela foi definida sem acesso a build em tempo real e pode já ter uma
versão mais nova disponível.

Se durante a implementação de um spec você identificar necessidade de uma
dependência que não está no `pom.xml`/`pyproject.toml`, adicione — os specs listam
requisitos funcionais, não a lista exaustiva de bibliotecas.

## Regras que não devem ser quebradas

- Regra de dependência da Clean Architecture (`domain` nunca importa framework)
  — ver `specs/architecture-patterns.md`
- Nenhum serviço acessa a tabela de banco de outro serviço diretamente
- Reconhecimento facial está fora de escopo desta fase — não implementar, mesmo
  que pareça natural ao mexer no `auth-service` ou em identificação de pessoas
- Ao final de uma sessão, atualizar `specs/progress.md` com o status real
