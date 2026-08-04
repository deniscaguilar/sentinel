# Spec: edge-agent

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Python 3.11, YOLOX (Apache 2.0), OpenCV, paho-mqtt
- **Camada**: Edge (roda no gateway local da agência, não na AWS)
- **Tipo**: Serviço standalone, containerizado (Docker), sem API HTTP exposta publicamente

## Contexto de negócio

Captura o vídeo das câmeras IP via RTSP, roda inferência local com YOLOX para os casos
de uso do piloto, e envia apenas eventos estruturados (não vídeo bruto) para a AWS.
É o único componente que processa pixel diretamente — existe pra manter o custo de
banda e de compute na nuvem baixo.

## Requisitos funcionais

- RF01: Conectar via RTSP/ONVIF a N câmeras configuradas (piloto: 2)
- RF02: Rodar inferência YOLOX sobre cada frame (ou frame amostrado, ex. 1 a cada 3-5)
  para os casos de uso ativos no piloto:
  - Contagem de pessoas / fluxo
  - Detecção de objetos abandonados
  - Detecção de permanência em área restrita (loitering em zona configurada)
  - Uso indevido de dispositivo móvel (classe de objeto "celular" próxima a pessoa)
- RF03: Ao detectar um evento, montar o envelope padrão (ver overview), incluindo
  `metadata` específico do `event_type`
- RF04: Gravar um clipe curto (5-15s) ou snapshot em disco local quando o evento
  justificar, e enfileirar para upload
- RF05: Publicar evento via MQTT/TLS para o tópico `sites/{site_id}/events`
- RF06: Fazer upload assíncrono do clipe/snapshot para S3 via URL pré-assinada obtida
  do `media-service`
- RF07: Manter fila local (disco) de eventos e uploads pendentes quando a conexão com
  a internet cair; drenar a fila quando a conexão voltar
- RF08: Reportar telemetria de saúde (uptime, uso de CPU/GPU, FPS de inferência, câmeras
  conectadas) periodicamente para o `device-fleet-service`

## Requisitos não funcionais

- RNF01: Rodar em hardware de entrada (Jetson Orin Nano 8GB ou equivalente) com latência
  de detecção < 2s por evento
- RNF02: Resiliente a queda de internet por até 24h sem perda de evento (fila local)
- RNF03: Não enviar vídeo bruto para a nuvem em nenhuma circunstância — apenas
  metadados e clipes curtos sob demanda de evento
- RNF04: Logs estruturados localmente com rotação (evitar encher o disco do gateway)

## Metadata por event_type

```json
// person.count
{ "count": 12, "zone_id": "entrada_principal" }

// object.abandoned
{ "object_class": "mochila", "location_x": 0.42, "location_y": 0.61, "stationary_seconds": 180 }

// person.loitering
{ "zone_id": "area_restrita_01", "duration_seconds": 320 }

// device_usage.detected
{ "device_class": "celular", "person_bbox": [x, y, w, h] }
```

## Integrações

- **MQTT/TLS** → AWS IoT Core (publica eventos)
- **HTTPS** → `media-service` (solicita URL pré-assinada, faz upload direto ao S3)
- **MQTT** → `device-fleet-service` (telemetria de saúde, recebe comandos de
  atualização de modelo)

## Configuração esperada (via arquivo local ou variável de ambiente)

```yaml
gateway_id: uuid
site_id: uuid
cameras:
  - camera_id: uuid
    rtsp_url: rtsp://...
    zones:
      - id: area_restrita_01
        polygon: [[x,y], [x,y], ...]
mqtt:
  broker: xxx.iot.sa-east-1.amazonaws.com
  cert_path: /certs/device.pem.crt
```

## Critérios de aceite (piloto)

- [ ] Conecta e mantém stream estável nas 2 câmeras por 24h contínuas
- [ ] Gera eventos corretos para os 4 casos de uso listados em RF02, com taxa de falso
      positivo documentada
- [ ] Sobrevive a uma queda de internet simulada de 1h sem perder eventos
- [ ] Consumo de CPU/GPU do gateway documentado sob carga normal

## Fora de escopo (piloto)

- Reconhecimento facial
- Múltiplas câmeras por zona com correlação espacial entre câmeras (fica pro
  `correlation-enrichment-service` na nuvem)
- Ajuste automático de modelo (fine-tuning) — modelo é fixo no piloto
