terraform {
  required_providers {
    aws    = { source = "hashicorp/aws" }
    random = { source = "hashicorp/random" }
  }
}

# 4 separate db.t4g.micro instances (identity/core/hiring/talent), NOT one
# instance with 4 logical databases. Terraform has no native
# aws_rds_database resource — "one instance, many DBs" cleanly requires the
# community cyrilgdn/postgresql provider connecting *into* the instance at
# apply time, which isn't reviewable as plain HCL and can't be validated in
# an environment with no AWS credentials anyway. Four instances is
# ~4x db.t4g.micro's cost (~$50/mo vs. ~$13/mo for one) — real money for a
# portfolio project, flagged in the README, but this is the version that's
# actually reviewable without a second provider's runtime behavior baked in.

variable "name_prefix" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "data_security_group_id" { type = string }
variable "db_username" {
  type    = string
  default = "gurukul"
}
variable "service_databases" {
  type    = list(string)
  default = ["identity", "core", "hiring", "talent"]
}
variable "instance_class" {
  type    = string
  default = "db.t4g.micro"
}

resource "aws_db_subnet_group" "this" {
  name       = "${var.name_prefix}-db-subnets"
  subnet_ids = var.private_subnet_ids
  tags       = { Name = "${var.name_prefix}-db-subnets" }
}

resource "random_password" "db" {
  for_each = toset(var.service_databases)
  length   = 24
  special  = false # simplifies passing through ECS task env vars without extra escaping
}

resource "aws_db_instance" "this" {
  for_each = toset(var.service_databases)

  identifier             = "${var.name_prefix}-${each.key}-db"
  engine                 = "postgres"
  engine_version         = "16"
  instance_class         = var.instance_class
  allocated_storage      = 20
  db_name                = "${each.key}_db"
  username               = var.db_username
  password               = random_password.db[each.key].result
  db_subnet_group_name   = aws_db_subnet_group.this.name
  vpc_security_group_ids = [var.data_security_group_id]

  # Single-AZ, no read replica, 7-day backup retention — matches "get the
  # topology right, don't over-invest" for a demo. A production pass would
  # add multi_az = true and a longer backup window per service's actual RPO.
  multi_az                = false
  backup_retention_period = 7
  skip_final_snapshot     = true
  deletion_protection     = false

  tags = { Name = "${var.name_prefix}-${each.key}-db" }
}

output "endpoints" {
  value = { for k, v in aws_db_instance.this : k => v.address }
}
output "passwords" {
  value     = { for k, v in random_password.db : k => v.result }
  sensitive = true
}
output "database_names" {
  value = var.service_databases
}
