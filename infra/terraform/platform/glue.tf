# Catalogo para o Athena consultar (RF05 do analytics-api-service,
# sentinel.analytics.athena.database/events-table na application.yml
# daquele servico). Tabela/bucket ficam vazios ate um pipeline real de
# ingestao de eventos brutos existir (bloqueio conhecido, specs/progress.md
# - nenhum servico deste projeto escreve aqui hoje) - provisionados mesmo
# assim para a consulta falhar por resultado vazio, nao por "tabela nao
# existe". Schema espelha o envelope padrao de evento (specs/00-overview.md).
# Sem particionamento (site_id/date, mencionado no overview) enquanto nao
# houver um produtor real definindo o layout exato dos arquivos no S3.

resource "aws_glue_catalog_database" "events" {
  name = "sentinel_events"
}

resource "aws_glue_catalog_table" "raw_events" {
  name          = "raw_events"
  database_name = aws_glue_catalog_database.events.name
  table_type    = "EXTERNAL_TABLE"

  parameters = {
    classification = "json"
  }

  storage_descriptor {
    location      = "s3://${aws_s3_bucket.events_raw.bucket}/"
    input_format  = "org.apache.hadoop.mapred.TextInputFormat"
    output_format = "org.apache.hadoop.hive.ql.io.HiveIgnoreKeyTextOutputFormat"

    ser_de_info {
      serialization_library = "org.openx.data.jsonserde.JsonSerDe"
    }

    columns {
      name = "schema_version"
      type = "string"
    }
    columns {
      name = "event_id"
      type = "string"
    }
    columns {
      name = "event_type"
      type = "string"
    }
    columns {
      name = "site_id"
      type = "string"
    }
    columns {
      name = "camera_id"
      type = "string"
    }
    columns {
      name = "gateway_id"
      type = "string"
    }
    columns {
      name = "detected_at"
      type = "timestamp"
    }
    columns {
      name = "received_at"
      type = "timestamp"
    }
    columns {
      name = "confidence"
      type = "double"
    }
    columns {
      name = "metadata"
      type = "string"
    }
    columns {
      name = "media_ref"
      type = "string"
    }
  }
}
