# syntax=docker/dockerfile:1
#
# Este serviço roda fisicamente no gateway (Jetson Orin Nano), não em ECS —
# ver docker-compose.yml e specs/01-edge-agent-spec.md. A imagem existe para:
#   1. build/test reproduzíveis em CI (ver .github/workflows/ci.yml);
#   2. simulação manual opcional sem hardware real de câmera/GPU.
# Requer python:3.11-slim (glibc) — opencv-python-headless e onnxruntime não
# publicam wheels manylinux para musl/Alpine (ver specs/progress.md, sessão
# edge-agent).

FROM python:3.11-slim AS build
# WORKDIR igual ao do runtime: "uv sync" sem --no-editable instala o próprio
# pacote em modo editable (aponta para este caminho absoluto) — se os dois
# estágios usassem diretórios diferentes, o import quebraria no runtime.
WORKDIR /app
RUN pip install --no-cache-dir uv
COPY pyproject.toml uv.lock README.md ./
RUN --mount=type=cache,target=/root/.cache/uv \
    uv sync --frozen --no-dev --no-install-project
COPY src ./src
RUN --mount=type=cache,target=/root/.cache/uv \
    uv sync --frozen --no-dev

FROM python:3.11-slim AS runtime
# libglib2.0-0: dependência de runtime do opencv-python-headless.
# libgomp1: dependência de runtime do onnxruntime (OpenMP).
RUN apt-get update \
    && apt-get install -y --no-install-recommends libglib2.0-0 libgomp1 \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd -r sentinel && useradd -r -g sentinel sentinel

WORKDIR /app
COPY --from=build /app/.venv ./.venv
COPY --from=build /app/src ./src
ENV PATH="/app/.venv/bin:${PATH}" \
    PYTHONUNBUFFERED=1

RUN chown -R sentinel:sentinel /app
USER sentinel

# Config real do gateway (câmeras RTSP, broker MQTT, zonas) é sempre externa —
# monte um arquivo em /etc/edge-agent/config.yaml ou aponte
# EDGE_AGENT_CONFIG_PATH para outro caminho.
ENTRYPOINT ["python", "-m", "edge_agent.main"]
