terraform {
  required_providers {
    aws    = { source = "hashicorp/aws" }
    random = { source = "hashicorp/random" }
  }
}

# Every secret an ECS task needs (JWT signing secret, the internal-API shared
# key, DB passwords) goes through Secrets Manager and is referenced by ARN
# in the task definition's `secrets` block — never as a plaintext
# environment variable, unlike the local docker-compose file (which
# hardcodes obviously-fake dev values on purpose, since that file is meant
# to be readable/runnable without any secrets infrastructure at all).

variable "name_prefix" { type = string }
# Split deliberately: for_each needs a key set Terraform can plan against,
# and a sensitive-marked map's keys count as derived-from-sensitive (even
# though the keys themselves — service names — aren't secret at all) and
# Terraform refuses to use them for for_each. db_names is the plain,
# non-sensitive key list; db_passwords supplies the sensitive values,
# looked up per-key inside the resource body where sensitivity is fine.
variable "db_names" {
  type = list(string)
}
variable "db_passwords" {
  type      = map(string)
  sensitive = true
}

resource "random_password" "jwt_secret" {
  length  = 64
  special = false
}

resource "random_password" "internal_api_key" {
  length  = 48
  special = false
}

resource "aws_secretsmanager_secret" "jwt_secret" {
  name = "${var.name_prefix}/jwt-secret"
}
resource "aws_secretsmanager_secret_version" "jwt_secret" {
  secret_id     = aws_secretsmanager_secret.jwt_secret.id
  secret_string = random_password.jwt_secret.result
}

resource "aws_secretsmanager_secret" "internal_api_key" {
  name = "${var.name_prefix}/internal-api-key"
}
resource "aws_secretsmanager_secret_version" "internal_api_key" {
  secret_id     = aws_secretsmanager_secret.internal_api_key.id
  secret_string = random_password.internal_api_key.result
}

resource "aws_secretsmanager_secret" "db_password" {
  for_each = toset(var.db_names)
  name     = "${var.name_prefix}/${each.key}-db-password"
}
resource "aws_secretsmanager_secret_version" "db_password" {
  for_each      = toset(var.db_names)
  secret_id     = aws_secretsmanager_secret.db_password[each.key].id
  secret_string = var.db_passwords[each.key]
}

output "jwt_secret_arn" { value = aws_secretsmanager_secret.jwt_secret.arn }
output "internal_api_key_arn" { value = aws_secretsmanager_secret.internal_api_key.arn }
output "db_password_arns" {
  value = { for k, v in aws_secretsmanager_secret.db_password : k => v.arn }
}
