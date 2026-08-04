# edge-agent — Sentinel

Parte da plataforma **Sentinel** (visão computacional com IA).

- **Spec (SDD)**: [../../specs/01-edge-agent-spec.md](../../specs/01-edge-agent-spec.md)
- **Convenções gerais**: [../../specs/00-overview.md](../../specs/00-overview.md)
- **Padrões de arquitetura**: [../../specs/architecture-patterns.md](../../specs/architecture-patterns.md)
- **Stack**: Python 3.11 + YOLOX, uv, Ruff, ty/mypy, pytest
- **Status**: ver [../../specs/progress.md](../../specs/progress.md)

## Estrutura

```
src/edge_agent/
  domain/               entidades puras (Frame, DetectionEvent...), sem dependência externa
  application/
    ports/               Protocols — contratos que a infraestrutura implementa
    use_cases/            orquestração da regra de negócio (ex.: ProcessFrameUseCase)
  infrastructure/
    capture/               RTSP/ONVIF (implementa FrameSource)
    inference/              YOLOX (implementa ObjectDetector)
    messaging/               MQTT/TLS (implementa EventPublisher)
    storage/                  upload S3 (implementa MediaUploader)
    queue/                     fila local em disco para resiliência offline
tests/
  unit/          testes de domain e application, sem I/O real
  integration/    testes que tocam câmera/rede/disco de verdade
```

## Setup local

```bash
uv sync
uv run pytest
uv run ruff check .
```

Antes de implementar, leia o overview, o spec e o documento de padrões de
arquitetura linkados acima — eles são a fonte da verdade sobre requisitos,
contrato de evento e a regra de dependência entre camadas.
