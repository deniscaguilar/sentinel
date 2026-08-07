data "aws_availability_zones" "available" {
  state = "available"
}

locals {
  azs = slice(data.aws_availability_zones.available.names, 0, var.az_count)
}

resource "aws_vpc" "main" {
  cidr_block           = var.vpc_cidr
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = { Name = "sentinel-${var.environment}" }
}

resource "aws_internet_gateway" "main" {
  vpc_id = aws_vpc.main.id
  tags   = { Name = "sentinel-${var.environment}" }
}

# Subnets públicas: só o ALB vive aqui.
resource "aws_subnet" "public" {
  for_each = toset(local.azs)

  vpc_id                  = aws_vpc.main.id
  availability_zone       = each.value
  cidr_block              = cidrsubnet(var.vpc_cidr, 8, index(local.azs, each.value))
  map_public_ip_on_launch = true

  tags = { Name = "sentinel-${var.environment}-public-${each.value}" }
}

# Subnets privadas: tasks ECS e RDS — sem IP público, saem para a internet
# (pull de imagem ECR, chamadas à AWS API) via NAT Gateway.
resource "aws_subnet" "private" {
  for_each = toset(local.azs)

  vpc_id            = aws_vpc.main.id
  availability_zone = each.value
  cidr_block        = cidrsubnet(var.vpc_cidr, 8, index(local.azs, each.value) + 100)

  tags = { Name = "sentinel-${var.environment}-private-${each.value}" }
}

resource "aws_eip" "nat" {
  count  = var.nat_gateway_count
  domain = "vpc"
  tags   = { Name = "sentinel-${var.environment}-nat-${count.index}" }
}

# Um NAT Gateway por padrão (var.nat_gateway_count = 1) vive na primeira AZ —
# todas as subnets privadas saem por ele. Ver variables.tf: economia
# deliberada do piloto, não HA (aumentar nat_gateway_count para az_count
# se/quando a fase de expansão exigir).
resource "aws_nat_gateway" "main" {
  count = var.nat_gateway_count

  allocation_id = aws_eip.nat[count.index].id
  subnet_id     = aws_subnet.public[local.azs[count.index]].id
  tags          = { Name = "sentinel-${var.environment}-${count.index}" }

  depends_on = [aws_internet_gateway.main]
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id
  tags   = { Name = "sentinel-${var.environment}-public" }

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.main.id
  }
}

resource "aws_route_table_association" "public" {
  for_each = aws_subnet.public

  subnet_id      = each.value.id
  route_table_id = aws_route_table.public.id
}

# Uma route table privada por AZ, apontando para o NAT Gateway correspondente
# (ou sempre o [0] se nat_gateway_count < az_count).
resource "aws_route_table" "private" {
  for_each = toset(local.azs)

  vpc_id = aws_vpc.main.id
  tags   = { Name = "sentinel-${var.environment}-private-${each.value}" }

  route {
    cidr_block     = "0.0.0.0/0"
    nat_gateway_id = aws_nat_gateway.main[min(index(local.azs, each.value), var.nat_gateway_count - 1)].id
  }
}

resource "aws_route_table_association" "private" {
  for_each = aws_subnet.private

  subnet_id      = each.value.id
  route_table_id = aws_route_table.private[each.key].id
}
