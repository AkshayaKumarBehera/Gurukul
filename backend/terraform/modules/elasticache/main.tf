terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

# Two separate replication groups, matching the local docker-compose split
# (redis-identity for refresh tokens, redis-cache for hiring-service's
# job-listing cache) — kept apart for the same reason locally: a shared
# cache manager already caused a real bug this session. talent-service and
# search-service need no Redis at all, so there are only two here, not five.

variable "name_prefix" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "data_security_group_id" { type = string }
variable "node_type" {
  type    = string
  default = "cache.t4g.micro"
}

resource "aws_elasticache_subnet_group" "this" {
  name       = "${var.name_prefix}-cache-subnets"
  subnet_ids = var.private_subnet_ids
}

resource "aws_elasticache_replication_group" "identity" {
  replication_group_id = "${var.name_prefix}-redis-identity"
  description          = "Refresh-token store for identity-service"
  node_type            = var.node_type
  num_cache_clusters   = 1 # single-AZ, no failover replica — demo-scale, see README
  engine               = "redis"
  engine_version       = "7.1"
  port                 = 6379
  subnet_group_name    = aws_elasticache_subnet_group.this.name
  security_group_ids   = [var.data_security_group_id]
}

resource "aws_elasticache_replication_group" "cache" {
  replication_group_id = "${var.name_prefix}-redis-cache"
  description          = "hiring-service's jobSearch cache"
  node_type            = var.node_type
  num_cache_clusters   = 1
  engine               = "redis"
  engine_version       = "7.1"
  port                 = 6379
  subnet_group_name    = aws_elasticache_subnet_group.this.name
  security_group_ids   = [var.data_security_group_id]
}

output "identity_redis_endpoint" { value = aws_elasticache_replication_group.identity.primary_endpoint_address }
output "cache_redis_endpoint" { value = aws_elasticache_replication_group.cache.primary_endpoint_address }
