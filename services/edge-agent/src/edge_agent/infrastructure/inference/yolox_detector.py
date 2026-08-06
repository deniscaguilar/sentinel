"""Adapter YOLOX — implementa ObjectDetector via ONNX Runtime (RF02).

Espera um modelo YOLOX já exportado para ONNX (`tools/export_onnx.py` do
repositório oficial Megvii-BaseDetection/YOLOX, Apache 2.0 — o export é uma
etapa de build/preparação de modelo, fora do escopo do edge-agent em tempo
de execução). O pipeline de pré/pós-processamento (letterbox resize,
decodificação de grid e NMS) segue o algoritmo do demo oficial
`demo/ONNXRuntime/onnx_inference.py` do mesmo repositório, adaptado com type
hints para mypy strict.

Optou-se por ONNX Runtime em vez do pacote `pixeltable-yolox` (fork mantido
mais próximo do PyTorch) por dois motivos: (1) esse fork depende de
`opencv-python` não-headless, que conflita com `opencv-python-headless` já
usado por infrastructure.capture (ambos publicam o módulo `cv2`); (2) ONNX
Runtime é o caminho padrão de deploy em hardware de borda (Jetson Orin Nano,
RNF01), evitando a dependência pesada de torch/torchvision para inferência.
Decisão registrada em specs/progress.md.

Mapeia as classes COCO do modelo para os rótulos de negócio esperados no
envelope de evento (specs/01-edge-agent-spec.md, seção "Metadata por
event_type") — classes COCO fora do mapeamento (75 das 80 classes) são
descartadas, pois não correspondem a nenhum dos 4 casos de uso do piloto
(RF02).

Execution providers (RNF01, Jetson Orin Nano): por padrão só
CPUExecutionProvider (sempre disponível, preserva o comportamento anterior
em qualquer ambiente sem GPU — dev machines, CI). Em produção no Jetson, o
onnxruntime fornecido pelo JetPack da NVIDIA (não o wheel genérico do PyPI,
que é CPU-only) inclui TensorrtExecutionProvider/CUDAExecutionProvider — a
lista de preferência é configurável via `model_providers` no config.yaml
(ver specs/01-edge-agent-spec.md e infrastructure/config/models.py). Não
validado contra hardware Jetson real nesta sessão.
"""
from __future__ import annotations

import logging
from typing import cast

import cv2
import numpy as np
import numpy.typing as npt
import onnxruntime as ort

from edge_agent.domain.detection import BoundingBox, Frame, RawDetection
from edge_agent.domain.object_classes import CELL_PHONE, PERSON

logger = logging.getLogger(__name__)

_COCO_CLASS_NAMES: tuple[str, ...] = (
    "person", "bicycle", "car", "motorcycle", "airplane", "bus", "train", "truck",
    "boat", "traffic light", "fire hydrant", "stop sign", "parking meter", "bench",
    "bird", "cat", "dog", "horse", "sheep", "cow", "elephant", "bear", "zebra",
    "giraffe", "backpack", "umbrella", "handbag", "tie", "suitcase", "frisbee",
    "skis", "snowboard", "sports ball", "kite", "baseball bat", "baseball glove",
    "skateboard", "surfboard", "tennis racket", "bottle", "wine glass", "cup",
    "fork", "knife", "spoon", "bowl", "banana", "apple", "sandwich", "orange",
    "broccoli", "carrot", "hot dog", "pizza", "donut", "cake", "chair", "couch",
    "potted plant", "bed", "dining table", "toilet", "tv", "laptop", "mouse",
    "remote", "keyboard", "cell phone", "microwave", "oven", "toaster", "sink",
    "refrigerator", "book", "clock", "vase", "scissors", "teddy bear", "hair drier",
    "toothbrush",
)  # fmt: skip

_BUSINESS_CLASS_BY_COCO_NAME: dict[str, str] = {
    "person": PERSON,
    "backpack": "mochila",
    "handbag": "bolsa",
    "suitcase": "mala",
    "cell phone": CELL_PHONE,
}

_INPUT_HEIGHT = 640
_INPUT_WIDTH = 640
_STRIDES: tuple[int, ...] = (8, 16, 32)
_CONFIDENCE_THRESHOLD = 0.35
_NMS_THRESHOLD = 0.45
_DEFAULT_PROVIDERS: tuple[str, ...] = ("CPUExecutionProvider",)


class OnnxProviderUnavailableError(Exception):
    """Nenhum dos execution providers configurados está disponível neste
    onnxruntime instalado — falha alto (erro de configuração), em vez de
    silenciosamente rodar num provider diferente do pedido."""


class YoloxOnnxDetector:
    def __init__(
        self,
        model_path: str,
        confidence_threshold: float = _CONFIDENCE_THRESHOLD,
        nms_threshold: float = _NMS_THRESHOLD,
        providers: list[str] | None = None,
    ) -> None:
        resolved_providers = _resolve_providers(providers or list(_DEFAULT_PROVIDERS))
        logger.info("YOLOX ONNX Runtime usando execution providers: %s", resolved_providers)
        self._session = ort.InferenceSession(model_path, providers=resolved_providers)
        self._input_name = self._session.get_inputs()[0].name
        self._confidence_threshold = confidence_threshold
        self._nms_threshold = nms_threshold

    def detect(self, frame: Frame) -> list[RawDetection]:
        image = cast(npt.NDArray[np.uint8], frame.image)
        padded, ratio = _preprocess(image)
        raw_output = self._session.run(None, {self._input_name: padded[None, :, :, :]})[0]
        decoded = _decode_outputs(raw_output[0])
        detections = _postprocess(decoded, ratio, self._confidence_threshold, self._nms_threshold)
        return _to_raw_detections(detections, image.shape[1], image.shape[0])


def _resolve_providers(requested: list[str]) -> list[str]:
    available = ort.get_available_providers()
    resolved = [provider for provider in requested if provider in available]
    unavailable = [provider for provider in requested if provider not in available]
    if unavailable:
        logger.warning(
            "Execution providers indisponíveis neste onnxruntime, ignorados: %s "
            "(disponíveis: %s)",
            unavailable,
            available,
        )
    if not resolved:
        raise OnnxProviderUnavailableError(
            f"Nenhum dos execution providers configurados está disponível: {requested} "
            f"(disponíveis neste ambiente: {available})"
        )
    return resolved


def _preprocess(image: npt.NDArray[np.uint8]) -> tuple[npt.NDArray[np.float32], float]:
    padded_img = np.full((_INPUT_HEIGHT, _INPUT_WIDTH, 3), 114, dtype=np.uint8)
    ratio = min(_INPUT_HEIGHT / image.shape[0], _INPUT_WIDTH / image.shape[1])
    resized = cv2.resize(
        image,
        (int(image.shape[1] * ratio), int(image.shape[0] * ratio)),
        interpolation=cv2.INTER_LINEAR,
    ).astype(np.uint8)
    padded_img[: resized.shape[0], : resized.shape[1]] = resized
    transposed = padded_img.transpose(2, 0, 1)
    return np.ascontiguousarray(transposed, dtype=np.float32), ratio


def _decode_outputs(outputs: npt.NDArray[np.float32]) -> npt.NDArray[np.float32]:
    """Converte a saída bruta do modelo (deltas relativos ao grid de cada
    stride) em coordenadas absolutas no espaço de entrada (640x640)."""
    grids = []
    strides_per_cell = []
    for stride in _STRIDES:
        grid_height, grid_width = _INPUT_HEIGHT // stride, _INPUT_WIDTH // stride
        x_coords, y_coords = np.meshgrid(np.arange(grid_width), np.arange(grid_height))
        grid = np.stack((x_coords, y_coords), axis=2).reshape(-1, 2)
        grids.append(grid)
        strides_per_cell.append(np.full((grid.shape[0], 1), stride))

    all_grids = np.concatenate(grids, axis=0)
    all_strides = np.concatenate(strides_per_cell, axis=0)
    outputs[:, :2] = (outputs[:, :2] + all_grids) * all_strides
    outputs[:, 2:4] = np.exp(outputs[:, 2:4]) * all_strides
    return outputs


def _postprocess(
    decoded: npt.NDArray[np.float32],
    ratio: float,
    score_threshold: float,
    nms_threshold: float,
) -> list[tuple[float, float, float, float, float, int]]:
    centers_and_sizes = decoded[:, :4]
    scores = decoded[:, 4:5] * decoded[:, 5:]

    box_corners = np.empty_like(centers_and_sizes)
    box_corners[:, 0] = centers_and_sizes[:, 0] - centers_and_sizes[:, 2] / 2
    box_corners[:, 1] = centers_and_sizes[:, 1] - centers_and_sizes[:, 3] / 2
    box_corners[:, 2] = centers_and_sizes[:, 0] + centers_and_sizes[:, 2] / 2
    box_corners[:, 3] = centers_and_sizes[:, 1] + centers_and_sizes[:, 3] / 2
    box_corners /= ratio

    class_ids = scores.argmax(axis=1)
    class_scores = scores[np.arange(len(class_ids)), class_ids]
    keep_mask = class_scores > score_threshold
    if not np.any(keep_mask):
        return []

    filtered_boxes = box_corners[keep_mask]
    filtered_scores = class_scores[keep_mask]
    filtered_classes = class_ids[keep_mask]
    keep_indices = _nms(filtered_boxes, filtered_scores, nms_threshold)

    return [
        (
            float(filtered_boxes[i][0]),
            float(filtered_boxes[i][1]),
            float(filtered_boxes[i][2]),
            float(filtered_boxes[i][3]),
            float(filtered_scores[i]),
            int(filtered_classes[i]),
        )
        for i in keep_indices
    ]


def _nms(
    boxes: npt.NDArray[np.float32], scores: npt.NDArray[np.float32], nms_threshold: float
) -> list[int]:
    """NMS class-agnostic (mesma simplificação do demo oficial YOLOX) — as
    poucas classes que interessam ao piloto (RF02) raramente colidem entre
    si na mesma região da imagem."""
    x1, y1, x2, y2 = boxes[:, 0], boxes[:, 1], boxes[:, 2], boxes[:, 3]
    areas = (x2 - x1) * (y2 - y1)
    order = scores.argsort()[::-1]

    keep: list[int] = []
    while order.size > 0:
        i = order[0]
        keep.append(int(i))
        xx1 = np.maximum(x1[i], x1[order[1:]])
        yy1 = np.maximum(y1[i], y1[order[1:]])
        xx2 = np.minimum(x2[i], x2[order[1:]])
        yy2 = np.minimum(y2[i], y2[order[1:]])

        width = np.maximum(0.0, xx2 - xx1)
        height = np.maximum(0.0, yy2 - yy1)
        intersection = width * height
        union = areas[i] + areas[order[1:]] - intersection
        overlap = intersection / union

        remaining = np.where(overlap <= nms_threshold)[0]
        order = order[remaining + 1]
    return keep


def _to_raw_detections(
    detections: list[tuple[float, float, float, float, float, int]],
    image_width: int,
    image_height: int,
) -> list[RawDetection]:
    raw_detections: list[RawDetection] = []
    for x1, y1, x2, y2, score, class_id in detections:
        coco_name = _COCO_CLASS_NAMES[class_id]
        business_class = _BUSINESS_CLASS_BY_COCO_NAME.get(coco_name)
        if business_class is None:
            continue
        raw_detections.append(
            RawDetection(
                object_class=business_class,
                confidence=score,
                bbox=BoundingBox(
                    x=x1 / image_width,
                    y=y1 / image_height,
                    width=(x2 - x1) / image_width,
                    height=(y2 - y1) / image_height,
                ),
            )
        )
    return raw_detections
