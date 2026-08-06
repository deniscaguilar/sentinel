"""Renovação automática do JWT usado para chamar o media-service (RF06).

Um access token comum tem TTL curto (15min, RNF03 do auth-service) — um
gateway roda indefinidamente, então um token estático (recebido "pronto",
como antes) para de funcionar pouco depois do boot. Este adapter guarda um
*refresh* token (de vida mais longa, obtido uma vez via login humano de uma
conta de serviço) e chama `POST /api/v1/auth/refresh` pouco antes do access
token expirar.

O refresh do auth-service é rotativo (RefreshTokenUseCase revoga o token
antigo a cada uso e emite um par novo) — por isso o refresh token corrente é
persistido em disco (`token_path`) a cada renovação: sem isso, um restart do
edge-agent tentaria reusar um refresh token já revogado na última rotação
antes do restart, e ficaria permanentemente sem conseguir renovar.
"""
from __future__ import annotations

import logging
import os
import time
from pathlib import Path
from typing import Protocol

import requests

logger = logging.getLogger(__name__)

_REQUEST_TIMEOUT_SECONDS = 10
# Renova um pouco antes de expirar de fato, para não arriscar usar um token
# vencido numa chamada concorrente com a renovação.
_REFRESH_MARGIN_SECONDS = 60.0


class TokenProvider(Protocol):
    def get_token(self) -> str:
        """Retorna um access token válido, renovando-o se necessário."""
        ...


class TokenRefreshError(Exception):
    """Falha ao renovar o token junto ao auth-service. Quem chama decide o
    que fazer (ex.: S3MediaUploader propaga, DrainPendingUploadsUseCase
    mantém o item na fila para nova tentativa, RF07)."""


class RefreshingTokenProvider:
    def __init__(self, auth_service_url: str, initial_refresh_token: str, token_path: str) -> None:
        self._auth_service_url = auth_service_url.rstrip("/")
        self._token_path = Path(token_path)
        self._refresh_token = self._load_persisted_token() or initial_refresh_token
        self._access_token: str | None = None
        self._expires_at_monotonic: float = 0.0

    def get_token(self) -> str:
        if self._access_token is None or time.monotonic() >= self._expires_at_monotonic:
            self._refresh()
        assert self._access_token is not None
        return self._access_token

    def _refresh(self) -> None:
        try:
            response = requests.post(
                f"{self._auth_service_url}/api/v1/auth/refresh",
                json={"refreshToken": self._refresh_token},
                timeout=_REQUEST_TIMEOUT_SECONDS,
            )
            response.raise_for_status()
        except requests.RequestException as error:
            raise TokenRefreshError(
                f"Falha ao renovar token junto ao auth-service: {error}"
            ) from error

        body = response.json()
        self._access_token = body["accessToken"]
        self._refresh_token = body["refreshToken"]
        self._expires_at_monotonic = time.monotonic() + body["expiresIn"] - _REFRESH_MARGIN_SECONDS
        self._persist_token(self._refresh_token)
        logger.info("Token renovado junto ao auth-service, expira em %ss", body["expiresIn"])

    def _load_persisted_token(self) -> str | None:
        if not self._token_path.exists():
            return None
        return self._token_path.read_text().strip()

    def _persist_token(self, refresh_token: str) -> None:
        self._token_path.parent.mkdir(parents=True, exist_ok=True)
        # Chaves/tokens não devem ficar legíveis por outros usuários do gateway.
        fd = os.open(self._token_path, os.O_CREAT | os.O_WRONLY | os.O_TRUNC, 0o600)
        with os.fdopen(fd, "w") as handle:
            handle.write(refresh_token)
