"""Adapter de upload de mídia — implementa MediaUploader (RF06).

Segue o contrato real do media-service (specs/05-media-service-spec.md,
seção "API"): `POST /api/v1/media/upload-url` obtém a URL pré-assinada,
upload via PUT direto ao S3, depois `POST /api/v1/media/confirm` avisa o
media-service que o upload terminou. O edge-agent nunca guarda credenciais
AWS de longa duração (princípio de menor privilégio) — a única credencial
de nuvem no gateway é o certificado mTLS usado pelo MQTT (AWS IoT Core), ver
mqtt_client.py.

`upload_clip` retorna o `s3_key` (não uma URI `s3://bucket/...` completa) —
o media-service não devolve o nome do bucket na resposta de upload-url, e
consumidores devem obter a URL de visualização via
`GET /api/v1/media/{event_id}/view-url` (RF03 daquele serviço), não parsear
o media_ref bruto. Registrado em specs/progress.md.

O token de autenticação (JWT do auth-service) é obtido de um TokenProvider
(infrastructure.auth.RefreshingTokenProvider em produção) — renovado
automaticamente antes de expirar, já que a sessão do gateway é indefinida e
um access token tem TTL curto (15min).
"""
from __future__ import annotations

import mimetypes
import os
from typing import TYPE_CHECKING, Any
from uuid import UUID

import requests

if TYPE_CHECKING:
    from edge_agent.infrastructure.auth.refreshing_token_provider import TokenProvider

_REQUEST_TIMEOUT_SECONDS = 10
_UPLOAD_TIMEOUT_SECONDS = 30
_DEFAULT_CONTENT_TYPE = "application/octet-stream"


class MediaServiceUnavailableError(Exception):
    """media-service não respondeu ou recusou a solicitação. Quem chama
    decide o que fazer (ex.: manter o item na fila local, RF07)."""


class S3MediaUploader:
    def __init__(self, media_service_url: str, token_provider: TokenProvider) -> None:
        self._media_service_url = media_service_url.rstrip("/")
        self._token_provider = token_provider

    def upload_clip(self, event_id: UUID, file_path: str) -> str:
        upload_url, s3_key = self._request_upload_url(event_id)
        content_type = mimetypes.guess_type(file_path)[0] or _DEFAULT_CONTENT_TYPE
        size_bytes = os.path.getsize(file_path)

        with open(file_path, "rb") as clip_file:
            response = requests.put(
                upload_url,
                data=clip_file,
                headers={"Content-Type": content_type},
                timeout=_UPLOAD_TIMEOUT_SECONDS,
            )
        response.raise_for_status()

        self._confirm_upload(event_id, s3_key, size_bytes, content_type)
        return s3_key

    def _request_upload_url(self, event_id: UUID) -> tuple[str, str]:
        # media-service espera os DTOs em camelCase (UploadUrlRequest/
        # ConfirmUploadRequest) — nenhum serviço Java deste projeto configura
        # naming strategy snake_case no Jackson (specs/progress.md).
        body = self._post("/api/v1/media/upload-url", {"eventId": str(event_id)})
        return body["uploadUrl"], body["s3Key"]

    def _confirm_upload(
        self, event_id: UUID, s3_key: str, size_bytes: int, content_type: str
    ) -> None:
        self._post(
            "/api/v1/media/confirm",
            {
                "eventId": str(event_id),
                "s3Key": s3_key,
                "sizeBytes": size_bytes,
                "contentType": content_type,
            },
        )

    def _post(self, path: str, json_body: dict[str, Any]) -> dict[str, Any]:
        response = requests.post(
            f"{self._media_service_url}{path}",
            json=json_body,
            headers={"Authorization": f"Bearer {self._token_provider.get_token()}"},
            timeout=_REQUEST_TIMEOUT_SECONDS,
        )
        if not response.ok:
            raise MediaServiceUnavailableError(
                f"media-service recusou {path} (status={response.status_code})"
            )
        result: dict[str, Any] = response.json()
        return result
