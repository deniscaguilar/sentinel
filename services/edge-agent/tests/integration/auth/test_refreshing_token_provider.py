"""RF06: um access token comum expira em 15min (RNF03 do auth-service), mas
o gateway roda indefinidamente — RefreshingTokenProvider precisa renovar
automaticamente via refresh token (rotativo) e persistir o token rotacionado
em disco, para sobreviver a um restart do edge-agent sem tentar reusar um
refresh token já revogado.
"""
import time
from pathlib import Path
from unittest.mock import Mock, patch

import pytest
import requests

from edge_agent.infrastructure.auth.refreshing_token_provider import (
    RefreshingTokenProvider,
    TokenRefreshError,
)

_AUTH_URL = "http://auth-service:8080"


def _auth_response(access_token: str, refresh_token: str, expires_in: int = 900) -> Mock:
    response = Mock(ok=True)
    response.raise_for_status.return_value = None
    response.json.return_value = {
        "accessToken": access_token,
        "refreshToken": refresh_token,
        "tokenType": "Bearer",
        "expiresIn": expires_in,
    }
    return response


def test_get_token_refreshes_on_first_call(tmp_path: Path) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    provider = RefreshingTokenProvider(_AUTH_URL, "bootstrap-refresh", str(token_path))

    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-1", "refresh-1"),
    ) as mock_post:
        token = provider.get_token()

    assert token == "access-1"
    mock_post.assert_called_once_with(
        f"{_AUTH_URL}/api/v1/auth/refresh",
        json={"refreshToken": "bootstrap-refresh"},
        timeout=10,
    )


def test_get_token_persists_rotated_refresh_token(tmp_path: Path) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    provider = RefreshingTokenProvider(_AUTH_URL, "bootstrap-refresh", str(token_path))

    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-1", "refresh-rotated"),
    ):
        provider.get_token()

    assert token_path.read_text() == "refresh-rotated"


def test_reuses_cached_access_token_before_expiry(tmp_path: Path) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    provider = RefreshingTokenProvider(_AUTH_URL, "bootstrap-refresh", str(token_path))

    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-1", "refresh-1"),
    ) as mock_post:
        first = provider.get_token()
        second = provider.get_token()

    assert first == second == "access-1"
    mock_post.assert_called_once()


def test_refreshes_again_once_token_is_close_to_expiring(tmp_path: Path) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    provider = RefreshingTokenProvider(_AUTH_URL, "bootstrap-refresh", str(token_path))

    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-1", "refresh-1", expires_in=90),
    ):
        provider.get_token()

    # margem de renovação é de 60s — um token com expires_in=90s já deveria
    # ser considerado "vencendo" na chamada seguinte (90 - 60 = 30s de vida
    # útil real, tempo suficiente já ter passado neste teste em wall-clock).
    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.time.monotonic",
        return_value=time.monotonic() + 3600,
    ), patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-2", "refresh-2"),
    ) as mock_post:
        token = provider.get_token()

    assert token == "access-2"
    mock_post.assert_called_once()


def test_loads_persisted_refresh_token_on_startup_instead_of_bootstrap_value(
    tmp_path: Path,
) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    token_path.parent.mkdir(parents=True)
    token_path.write_text("previously-rotated-refresh-token")

    provider = RefreshingTokenProvider(_AUTH_URL, "stale-bootstrap-value", str(token_path))

    with patch(
        "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
        return_value=_auth_response("access-1", "refresh-1"),
    ) as mock_post:
        provider.get_token()

    mock_post.assert_called_once_with(
        f"{_AUTH_URL}/api/v1/auth/refresh",
        json={"refreshToken": "previously-rotated-refresh-token"},
        timeout=10,
    )


def test_raises_token_refresh_error_when_auth_service_unavailable(tmp_path: Path) -> None:
    token_path = tmp_path / "auth" / "refresh_token"
    provider = RefreshingTokenProvider(_AUTH_URL, "bootstrap-refresh", str(token_path))

    with (
        patch(
            "edge_agent.infrastructure.auth.refreshing_token_provider.requests.post",
            side_effect=requests.ConnectionError("connection refused"),
        ),
        pytest.raises(TokenRefreshError),
    ):
        provider.get_token()
