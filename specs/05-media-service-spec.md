# Spec: media-service

> Ler `00-overview.md` antes deste spec.

## Metadados

- **Stack**: Java 25 + Spring Boot 4.1.0, AWS SDK S3, PostgreSQL
- **Camada**: Cloud (ECS Fargate)
- **Tipo**: REST API

## Contexto de negócio

Gerencia o ciclo de vida de clipes e snapshots gerados pelos eventos: emissão de URLs
de upload para o `edge-agent`, registro do que foi armazenado, e política de retenção.
Nenhum outro serviço acessa o S3 de mídia diretamente.

## Requisitos funcionais

- RF01: Emitir URL pré-assinada de upload (PUT) para o `edge-agent`, dado um
  `event_id` esperado
- RF02: Registrar metadado do arquivo após upload confirmado (tamanho, content-type,
  s3_key, vinculado ao `event_id`)
- RF03: Emitir URL pré-assinada de leitura (GET) temporária para o dashboard exibir
  um clipe/snapshot
- RF04: Aplicar política de retenção: mover para classe de armazenamento mais barata
  (Glacier Instant Retrieval) após N dias configuráveis, deletar após M dias
- RF05: Endpoint para exclusão antecipada de mídia (uso de compliance/LGPD, mesmo sem
  biometria — imagem de pessoa ainda é dado pessoal)

## Requisitos não funcionais

- RNF01: URL de upload deve expirar em minutos (não horas) — reduz janela de uso
  indevido
- RNF02: Nenhum arquivo de mídia acessível publicamente sem URL assinada

## Modelo de dados (schema `media`)

```
media_files(id uuid pk, event_id uuid, s3_key text, content_type text, size_bytes bigint,
            storage_class text, uploaded_at timestamptz, expires_at timestamptz)
```

## API (principais endpoints)

```
POST /api/v1/media/upload-url     body: { event_id }  -> { upload_url, s3_key, expires_in }
POST /api/v1/media/confirm        body: { event_id, s3_key, size_bytes, content_type }
GET  /api/v1/media/{event_id}/view-url  -> { view_url, expires_in }
DELETE /api/v1/media/{event_id}
```

## Integrações

- **S3**: bucket dedicado a mídia de eventos, lifecycle policy configurada via IaC
- Consumido por `edge-agent` (upload) e `analytics-api-service` / dashboard (leitura)

## Critérios de aceite (piloto)

- [ ] Upload de clipe do piloto via URL assinada funcionando ponta a ponta
- [ ] Lifecycle policy testada com regra de poucos dias (validar mecanismo, não prazo real)
- [ ] Exclusão antecipada remove arquivo do S3 e do registro

## Fora de escopo (piloto)

- Transcodificação/compressão de vídeo (clipe é armazenado como o edge-agent gerou)
- CDN (CloudFront) para entrega — piloto usa URL assinada direta
