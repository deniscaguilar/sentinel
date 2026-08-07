# force_destroy = true nos 3 buckets: o piloto espera ciclos de
# apply/destroy pra teste (ver scripts apply.sh/destroy.sh) — sem isso,
# terraform destroy falha com "BucketNotEmpty" assim que qualquer objeto
# for gravado (ex.: um upload real do media-service durante um teste).
resource "aws_s3_bucket" "media" {
  bucket        = var.media_bucket_name
  force_destroy = true
  tags          = { Name = var.media_bucket_name }
}

resource "aws_s3_bucket_public_access_block" "media" {
  bucket                  = aws_s3_bucket.media.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "media" {
  bucket = aws_s3_bucket.media.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

# RF04 do media-service já implementa a política de retenção na aplicação
# (self-copy para GLACIER_IR + delete via job agendado, ver
# specs/progress.md) — nenhuma lifecycle rule nativa do S3 é necessária
# aqui, o app já faz isso ativamente.

resource "aws_s3_bucket" "athena_results" {
  bucket        = var.athena_results_bucket_name
  force_destroy = true
  tags          = { Name = var.athena_results_bucket_name }
}

resource "aws_s3_bucket_public_access_block" "athena_results" {
  bucket                  = aws_s3_bucket.athena_results.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "athena_results" {
  bucket = aws_s3_bucket.athena_results.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}

# Resultados de query do Athena nao precisam de retencao longa - reduz custo
# de storage ao longo do tempo (arquivos pequenos, um por execucao de query).
resource "aws_s3_bucket_lifecycle_configuration" "athena_results" {
  bucket = aws_s3_bucket.athena_results.id
  rule {
    id     = "expire-old-query-results"
    status = "Enabled"
    filter {}
    expiration {
      days = 30
    }
  }
}

resource "aws_s3_bucket" "events_raw" {
  bucket        = var.events_raw_bucket_name
  force_destroy = true
  tags          = { Name = var.events_raw_bucket_name }
}

resource "aws_s3_bucket_public_access_block" "events_raw" {
  bucket                  = aws_s3_bucket.events_raw.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_server_side_encryption_configuration" "events_raw" {
  bucket = aws_s3_bucket.events_raw.id
  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm = "AES256"
    }
  }
}
