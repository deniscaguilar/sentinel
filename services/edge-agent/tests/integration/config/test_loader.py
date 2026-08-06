from pathlib import Path

from edge_agent.infrastructure.config.loader import load_config

_SAMPLE_CONFIG = """
gateway_id: 11111111-1111-1111-1111-111111111111
site_id: 22222222-2222-2222-2222-222222222222
cameras:
  - camera_id: 33333333-3333-3333-3333-333333333333
    rtsp_url: rtsp://camera-1.local/stream
    zones:
      - id: area_restrita_01
        polygon: [[0, 0], [1, 0], [1, 1], [0, 1]]
mqtt:
  broker: xxx.iot.sa-east-1.amazonaws.com
  cert_path: /certs/device.pem.crt
  key_path: /certs/private.pem.key
  ca_path: /certs/root-ca.pem
media_service:
  url: https://media-service.internal
  auth_service_url: https://auth-service.internal
  auth_refresh_token: refresh-token-123
model_path: /models/yolox_s.onnx
"""


def test_load_config_parses_minimal_yaml(tmp_path: Path) -> None:
    config_path = tmp_path / "config.yaml"
    config_path.write_text(_SAMPLE_CONFIG)

    config = load_config(str(config_path))

    assert str(config.gateway_id) == "11111111-1111-1111-1111-111111111111"
    assert len(config.cameras) == 1
    assert config.cameras[0].zones[0].id == "area_restrita_01"
    assert config.mqtt.port == 8883  # valor default, não vem no YAML
    assert config.thresholds.loitering_seconds == 300.0  # valor default
    assert config.model_providers == ["CPUExecutionProvider"]  # valor default
