terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

# OPEN RISK, not resolved by this module (see backend/terraform/README.md):
# OpenSearch Service's wire protocol diverged from Elasticsearch after the
# 7.10 license fork. search-service uses spring-boot-starter-data-elasticsearch
# on Boot 3.4, which targets the Elasticsearch 8.x client protocol —
# compatibility against AWS OpenSearch Service specifically isn't verified
# here. Check this against current AWS docs (or spike it) before treating
# search-service as portable to this module as-is.

variable "name_prefix" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "data_security_group_id" { type = string }
variable "instance_type" {
  type    = string
  default = "t3.small.search"
}

resource "aws_opensearch_domain" "this" {
  domain_name    = "${var.name_prefix}-search"
  engine_version = "OpenSearch_2.15"

  cluster_config {
    instance_type  = var.instance_type
    instance_count = 1 # single-node — see README's HA tradeoff note
  }

  ebs_options {
    ebs_enabled = true
    volume_size = 20
  }

  vpc_options {
    subnet_ids         = [var.private_subnet_ids[0]]
    security_group_ids = [var.data_security_group_id]
  }

  encrypt_at_rest {
    enabled = true
  }
  node_to_node_encryption {
    enabled = true
  }

  tags = { Name = "${var.name_prefix}-search" }
}

output "endpoint" { value = aws_opensearch_domain.this.endpoint }
