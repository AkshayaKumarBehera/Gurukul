terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

# MSK Serverless is the default here — no capacity planning, scales with the
# two topics this system actually uses (hiring's two events + the two-hop
# signup saga), and has no per-broker cost floor to justify at this traffic
# level. A regular provisioned MSK cluster is kept below as a COMMENTED
# alternative for when real production throughput/latency requirements are
# known. Cheapest option of all — self-hosted Kafka on Fargate, same as the
# local docker-compose setup — is also legitimate for a demo and avoids MSK
# entirely; not modeled here since it's materially more ops work (KRaft
# config, storage, no managed patching) for a topology exercise like this.

variable "name_prefix" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "data_security_group_id" { type = string }

resource "aws_msk_serverless_cluster" "this" {
  cluster_name = "${var.name_prefix}-kafka"

  vpc_config {
    subnet_ids         = var.private_subnet_ids
    security_group_ids = [var.data_security_group_id]
  }

  client_authentication {
    sasl {
      iam {
        enabled = true
      }
    }
  }

  tags = { Name = "${var.name_prefix}-kafka" }
}

# --- Commented alternative: regular provisioned MSK ---
# resource "aws_msk_cluster" "this" {
#   cluster_name           = "${var.name_prefix}-kafka"
#   kafka_version          = "3.8.1"
#   number_of_broker_nodes = 2 # one per AZ, minimum for any real availability
#
#   broker_node_group_info {
#     instance_type   = "kafka.t3.small"
#     client_subnets  = var.private_subnet_ids
#     security_groups = [var.data_security_group_id]
#     storage_info {
#       ebs_storage_info {
#         volume_size = 100
#       }
#     }
#   }
# }

output "bootstrap_brokers" { value = aws_msk_serverless_cluster.this.bootstrap_brokers_sasl_iam }
