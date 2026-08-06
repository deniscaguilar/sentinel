"""RF06: upload de evidência precisa bater com o contrato do media-service
(UploadUrlRequest/ConfirmUploadRequest, DTOs em camelCase). Regressão do
achado em TESTE-E2E.md (achado 1): a versão anterior enviava snake_case
(event_id, s3_key, ...), que o media-service não conseguia desserializar
(400, campo obrigatório ausente).
"""
from pathlib import Path
from unittest.mock import Mock, patch
from uuid import uuid4

from edge_agent.infrastructure.storage.s3_media_uploader import S3MediaUploader


class FakeTokenProvider:
    def get_token(self) -> str:
        return "token-123"


def _clip_file(tmp_path: Path) -> str:
    path = tmp_path / "clip.jpg"
    path.write_bytes(b"fake-jpeg-bytes")
    return str(path)


def test_upload_clip_sends_camel_case_bodies_to_media_service(tmp_path: Path) -> None:
    event_id = uuid4()
    file_path = _clip_file(tmp_path)
    uploader = S3MediaUploader("http://media-service:8080", FakeTokenProvider())

    post_response = Mock(ok=True)
    post_response.json.side_effect = [
        {"uploadUrl": "http://localstack:4566/bucket/key?sig=abc", "s3Key": "media/event.jpg"},
        {},
    ]
    put_response = Mock()
    put_response.raise_for_status.return_value = None

    with (
        patch(
            "edge_agent.infrastructure.storage.s3_media_uploader.requests.post",
            return_value=post_response,
        ) as mock_post,
        patch(
            "edge_agent.infrastructure.storage.s3_media_uploader.requests.put",
            return_value=put_response,
        ),
    ):
        s3_key = uploader.upload_clip(event_id, file_path)

    assert s3_key == "media/event.jpg"

    upload_url_call, confirm_call = mock_post.call_args_list
    assert upload_url_call.args[0] == "http://media-service:8080/api/v1/media/upload-url"
    assert upload_url_call.kwargs["json"] == {"eventId": str(event_id)}
    assert upload_url_call.kwargs["headers"]["Authorization"] == "Bearer token-123"

    assert confirm_call.args[0] == "http://media-service:8080/api/v1/media/confirm"
    confirm_body = confirm_call.kwargs["json"]
    assert confirm_body["eventId"] == str(event_id)
    assert confirm_body["s3Key"] == "media/event.jpg"
    assert confirm_body["sizeBytes"] == len(b"fake-jpeg-bytes")
    assert confirm_body["contentType"] == "image/jpeg"
