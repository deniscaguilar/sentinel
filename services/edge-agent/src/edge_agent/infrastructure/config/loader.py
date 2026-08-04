"""Carrega a configuração do gateway a partir de um arquivo YAML local, com
o caminho vindo de variável de ambiente (RF01-RF08, ver
specs/01-edge-agent-spec.md, seção "Configuração esperada").
"""
from __future__ import annotations

import os

import yaml

from edge_agent.infrastructure.config.models import GatewayConfig

_CONFIG_PATH_ENV_VAR = "EDGE_AGENT_CONFIG_PATH"
_DEFAULT_CONFIG_PATH = "/etc/edge-agent/config.yaml"


def load_config(path: str | None = None) -> GatewayConfig:
    config_path = path or os.environ.get(_CONFIG_PATH_ENV_VAR, _DEFAULT_CONFIG_PATH)
    with open(config_path) as config_file:
        raw = yaml.safe_load(config_file)
    return GatewayConfig.model_validate(raw)
