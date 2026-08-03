terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

variable "name_prefix" { type = string }
variable "service_names" {
  type    = list(string)
  default = ["identity-service", "core-service", "hiring-service", "talent-service", "search-service"]
}

resource "aws_ecr_repository" "this" {
  for_each             = toset(var.service_names)
  name                 = "${var.name_prefix}/${each.key}"
  image_tag_mutability = "IMMUTABLE"
  image_scanning_configuration {
    scan_on_push = true
  }
  tags = { Name = "${var.name_prefix}-${each.key}" }
}

# Keep only the last 10 images per repo — otherwise every CI build accumulates
# forever and the cost/clutter grows unbounded for no benefit at this scale.
resource "aws_ecr_lifecycle_policy" "this" {
  for_each   = aws_ecr_repository.this
  repository = each.value.name
  policy = jsonencode({
    rules = [{
      rulePriority = 1
      description  = "Keep last 10 images"
      selection = {
        tagStatus   = "any"
        countType   = "imageCountMoreThan"
        countNumber = 10
      }
      action = { type = "expire" }
    }]
  })
}

output "repository_urls" {
  value = { for k, v in aws_ecr_repository.this : k => v.repository_url }
}
