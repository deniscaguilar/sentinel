resource "aws_ecr_repository" "services" {
  for_each = toset(local.service_names)

  name                 = "sentinel/${each.value}"
  image_tag_mutability = "MUTABLE" # precisa reescrever ":latest" a cada deploy (ver deploy.yml)
  # Sem isso, terraform destroy falha com "RepositoryNotEmpty" assim que o
  # deploy.yml publicar a primeira imagem (ver apply.sh/destroy.sh).
  force_delete = true

  image_scanning_configuration {
    scan_on_push = true
  }

  tags = { Name = each.value }
}

# Mantém só as últimas 20 imagens não usadas com tag "latest"/sha — evita
# custo de storage crescendo indefinidamente sem limitar o histórico útil
# para rollback manual.
resource "aws_ecr_lifecycle_policy" "services" {
  for_each = aws_ecr_repository.services

  repository = each.value.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "keep last 20 images"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 20
      }
      action = { type = "expire" }
    }]
  })
}
