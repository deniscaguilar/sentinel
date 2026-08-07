# Persiste ./keys do auth-service (RNF02: chaves RSA precisam sobreviver a
# um redeploy, ou todo JWT emitido antes vira inválido) — mesmo papel do
# volume Docker nomeado usado em docker-compose.yml, sem precisar mudar o
# código do auth-service: RsaKeyProvider já gera o par na primeira execução
# se os arquivos não existirem, e simplesmente os reusa se já existirem.

resource "aws_efs_file_system" "auth_keys" {
  encrypted = true
  tags      = { Name = "sentinel-${var.environment}-auth-keys" }
}

resource "aws_efs_mount_target" "auth_keys" {
  for_each = aws_subnet.private

  file_system_id  = aws_efs_file_system.auth_keys.id
  subnet_id       = each.value.id
  security_groups = [aws_security_group.efs.id]
}

resource "aws_efs_access_point" "auth_keys" {
  file_system_id = aws_efs_file_system.auth_keys.id

  posix_user {
    # uid/gid do usuário "sentinel" criado no Dockerfile do auth-service via
    # "addgroup -S sentinel && adduser -S sentinel -G sentinel" (Alpine) —
    # NÃO é 1000: confirmado rodando `id sentinel` na imagem real antes de
    # escrever isto (Alpine atribui UIDs/GIDs de sistema a partir de 100).
    uid = 100
    gid = 101
  }

  root_directory {
    path = "/auth-keys"
    creation_info {
      owner_uid   = 100
      owner_gid   = 101
      permissions = "700"
    }
  }

  tags = { Name = "sentinel-${var.environment}-auth-keys" }
}
