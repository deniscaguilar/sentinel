# Padrões de arquitetura e código — Sentinel

> Ler `00-overview.md` antes deste documento. Este arquivo é referenciado por todos
> os READMEs de serviço e deve ser lido antes de qualquer implementação — é o
> contrato de como o código é organizado, não o que ele faz (isso está em cada spec).

## Serviços Java — Clean Architecture

Baseado em Robert C. Martin, *The Clean Architecture*
(https://blog.cleancoder.com/uncle-bob/2012/08/13/the-clean-architecture.html).

**Regra de dependência**: código de uma camada só pode depender de camadas mais
internas. Nada na camada mais interna (`domain`) sabe que Spring, JPA ou HTTP existem.

```
com.sentinel.<servico>/
  domain/
    model/          Entities — regras de negócio centrais, POJOs/records puros
    exception/       Exceções de domínio (violação de regra de negócio)
  application/
    port/in/          Input ports — interfaces dos casos de uso
    port/out/          Output ports — interfaces do que o caso de uso precisa do mundo externo
    usecase/            Implementação dos casos de uso — só depende de port/in e port/out
  infrastructure/
    persistence/
      entity/            Entidades JPA — separadas do domain.model, nunca reutilizadas como um só
      repository/          Implementa port/out usando Spring Data JPA
    web/
      controller/           Controllers REST — traduzem HTTP <-> caso de uso, sem regra de negócio
      dto/                    Request/response DTOs — nunca expor domain.model na API
    messaging/               Implementa port/out para SQS/SNS/MQTT/IoT Core
    config/                    Beans, wiring, segurança — único lugar que "conhece" o Spring por completo
  <NomeDoServico>Application.java   Classe main (@SpringBootApplication)
```

### Regras práticas

- `domain` nunca importa `org.springframework.*`, `jakarta.persistence.*` nem
  `com.fasterxml.jackson.*`. Se uma classe em `domain` precisar de uma dessas
  importações, ela está na camada errada.
- Toda comunicação de `usecase` com o mundo externo passa por uma interface em
  `port/out` — o `usecase` nunca importa uma classe de `infrastructure` diretamente.
- Um controller REST não decide regra de negócio — ele valida entrada (DTO), chama
  um `port/in`, e traduz a saída de volta para DTO.
- Testes unitários de `domain` e `usecase` não sobem contexto Spring (sem
  `@SpringBootTest`) — usam apenas JUnit/Mockito, para rodar em milissegundos.
  Testes de `infrastructure` usam `@SpringBootTest`/Testcontainers quando precisam
  de banco real.

### Clean Code (Robert C. Martin) — convenções aplicadas em todos os serviços

- Métodos pequenos, uma responsabilidade por método/classe
- Nomes revelam intenção: `findActiveCameraById`, não `find` ou `getData`
- Sem números/strings mágicos — constantes nomeadas ou enums
- Tratamento de erro com exceções de domínio específicas, nunca `catch (Exception e)`
  genérico engolindo o erro
- Comentário só explica *por quê*, nunca *o quê* — código deve ser autoexplicativo
  o suficiente para não precisar de comentário de *o quê*

## edge-agent (Python) — estrutura e ferramentas

Sem framework equivalente ao Spring, mas a mesma regra de dependência da Clean
Architecture se aplica, adaptada a idiomas Python (`Protocol` no lugar de interface
Java, `dataclass` no lugar de entity).

```
edge-agent/
  pyproject.toml         fonte única de configuração (deps, ruff, mypy, pytest)
  src/edge_agent/
    domain/                entidades puras (dataclasses), zero dependência externa
    application/
      ports/                 Protocols — contrato que a infraestrutura implementa
      use_cases/              orquestração da regra de negócio
    infrastructure/
      capture/                  RTSP/ONVIF — implementa FrameSource
      inference/                  YOLOX — implementa ObjectDetector
      messaging/                    MQTT/TLS — implementa EventPublisher
      storage/                       S3 — implementa MediaUploader
      queue/                          fila local em disco (resiliência offline)
  tests/
    unit/          testa domain e application, sem I/O real (mocka os ports)
    integration/     testa infrastructure com câmera/rede/disco reais ou simulados
```

### Ferramentas (padrão 2026 para projetos Python novos)

- **uv** — instalação de Python, ambiente virtual, dependências e lockfile
  (substitui pip + venv + pip-tools)
- **Ruff** — lint e formatação em um único tool (substitui flake8 + black + isort)
- **mypy** (`strict = true`) — tipagem estática obrigatória em `src/`
- **pytest** — testes, com `tests/unit` rodando sem hardware/rede real

Comandos básicos:
```bash
uv sync              # instala dependências a partir do lockfile
uv run pytest        # roda testes
uv run ruff check .  # lint
uv run mypy src/     # checagem de tipos
```

### Convenções

- Toda função pública tem type hints — `mypy strict` reprova o CI sem isso
- `domain/` não importa `cv2`, `paho.mqtt`, `boto3` nem qualquer biblioteca de
  infraestrutura — só `dataclasses`, `enum`, `datetime`, tipos padrão
- Um `Protocol` em `application/ports/` descreve o contrato; a implementação
  concreta vive em `infrastructure/`, nunca o inverso
- Erros de hardware/rede (câmera offline, MQTT indisponível) são tratados na
  camada `infrastructure`, nunca deixados vazar como exceção genérica para o
  `use_case`

## Testes — convenção comum a Java e Python

- Testes de `domain`/`usecase` (Java) e `domain`/`application` (Python): rápidos,
  sem I/O real, cobrem regra de negócio
- Testes de `infrastructure`: podem ser mais lentos, cobrem integração real
  (banco, fila, câmera simulada)
- Critério de aceite de cada spec (seção "Critérios de aceite") deve virar teste
  automatizado sempre que possível — não só validação manual
