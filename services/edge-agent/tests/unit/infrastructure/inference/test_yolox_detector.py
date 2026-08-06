"""RNF01 (Jetson Orin Nano): a lista de execution providers do ONNX Runtime
é configurável (model_providers no config.yaml), com fallback seguro para os
que estiverem de fato disponíveis no ambiente — sem mascarar silenciosamente
um provider mal configurado quando nenhum dos pedidos existe.
"""
from unittest.mock import patch

import pytest

from edge_agent.infrastructure.inference.yolox_detector import (
    OnnxProviderUnavailableError,
    _resolve_providers,
)


def test_keeps_only_available_providers_in_requested_order() -> None:
    with patch(
        "edge_agent.infrastructure.inference.yolox_detector.ort.get_available_providers",
        return_value=["CPUExecutionProvider"],
    ):
        resolved = _resolve_providers(["TensorrtExecutionProvider", "CPUExecutionProvider"])

    assert resolved == ["CPUExecutionProvider"]


def test_keeps_all_when_everything_requested_is_available() -> None:
    with patch(
        "edge_agent.infrastructure.inference.yolox_detector.ort.get_available_providers",
        return_value=["TensorrtExecutionProvider", "CUDAExecutionProvider", "CPUExecutionProvider"],
    ):
        resolved = _resolve_providers(["TensorrtExecutionProvider", "CUDAExecutionProvider"])

    assert resolved == ["TensorrtExecutionProvider", "CUDAExecutionProvider"]


def test_raises_when_no_requested_provider_is_available() -> None:
    with (
        patch(
            "edge_agent.infrastructure.inference.yolox_detector.ort.get_available_providers",
            return_value=["CPUExecutionProvider"],
        ),
        pytest.raises(OnnxProviderUnavailableError),
    ):
        _resolve_providers(["TensorrtExecutionProvider"])
