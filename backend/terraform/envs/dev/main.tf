terraform {
  required_version = ">= 1.7"
  required_providers {
    aws    = { source = "hashicorp/aws", version = "~> 5.0" }
    random = { source = "hashicorp/random", version = "~> 3.6" }
  }
}

provider "aws" {
  region = var.aws_region
}

# ---------------------------------------------------------------------------
# Network
# ---------------------------------------------------------------------------
module "network" {
  source      = "../../modules/network"
  name_prefix = var.name_prefix
}

# ---------------------------------------------------------------------------
# Container registry
# ---------------------------------------------------------------------------
module "ecr" {
  source      = "../../modules/ecr"
  name_prefix = var.name_prefix
}

# ---------------------------------------------------------------------------
# Data stores
# ---------------------------------------------------------------------------
module "rds" {
  source                 = "../../modules/rds"
  name_prefix            = var.name_prefix
  vpc_id                 = module.network.vpc_id
  private_subnet_ids     = module.network.private_subnet_ids
  data_security_group_id = module.network.data_security_group_id
}

module "elasticache" {
  source                 = "../../modules/elasticache"
  name_prefix            = var.name_prefix
  private_subnet_ids     = module.network.private_subnet_ids
  data_security_group_id = module.network.data_security_group_id
}

module "opensearch" {
  source                 = "../../modules/opensearch"
  name_prefix            = var.name_prefix
  private_subnet_ids     = module.network.private_subnet_ids
  data_security_group_id = module.network.data_security_group_id
}

module "msk" {
  source                 = "../../modules/msk"
  name_prefix            = var.name_prefix
  vpc_id                 = module.network.vpc_id
  private_subnet_ids     = module.network.private_subnet_ids
  data_security_group_id = module.network.data_security_group_id
}

module "secrets" {
  source       = "../../modules/secrets"
  name_prefix  = var.name_prefix
  db_names     = module.rds.database_names
  db_passwords = module.rds.passwords
}

# ---------------------------------------------------------------------------
# ECS cluster + shared IAM roles + service discovery namespace
# ---------------------------------------------------------------------------
resource "aws_ecs_cluster" "this" {
  name = "${var.name_prefix}-cluster"
}

resource "aws_service_discovery_private_dns_namespace" "this" {
  name = "${var.name_prefix}.local"
  vpc  = module.network.vpc_id
}

data "aws_iam_policy_document" "ecs_assume_role" {
  statement {
    actions = ["sts:AssumeRole"]
    principals {
      type        = "Service"
      identifiers = ["ecs-tasks.amazonaws.com"]
    }
  }
}

# Execution role: pulls images from ECR, writes logs, reads secrets at
# container-start time — standard ECS execution-role shape.
resource "aws_iam_role" "ecs_execution" {
  name               = "${var.name_prefix}-ecs-execution"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume_role.json
}

resource "aws_iam_role_policy_attachment" "ecs_execution_managed" {
  role       = aws_iam_role.ecs_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

data "aws_iam_policy_document" "ecs_execution_secrets" {
  statement {
    actions = ["secretsmanager:GetSecretValue"]
    # One shared execution role for all 5 services (fine for this stage —
    # it only ever reads secrets at container-start time, no application
    # logic runs as this role), so it needs every secret ANY service might
    # reference, not just one arbitrarily-picked DB password. Scoping this
    # down to one execution role per service is a reasonable hardening step
    # if per-service secret isolation ever matters more than this file's
    # simplicity.
    resources = concat(
      [module.secrets.jwt_secret_arn, module.secrets.internal_api_key_arn],
      values(module.secrets.db_password_arns),
    )
  }
}

resource "aws_iam_role_policy" "ecs_execution_secrets" {
  name   = "${var.name_prefix}-ecs-execution-secrets"
  role   = aws_iam_role.ecs_execution.id
  policy = data.aws_iam_policy_document.ecs_execution_secrets.json
}

# Task role: what the running application itself can do against AWS APIs —
# here, just MSK IAM auth (Kafka client library authenticates as this role).
resource "aws_iam_role" "ecs_task" {
  name               = "${var.name_prefix}-ecs-task"
  assume_role_policy = data.aws_iam_policy_document.ecs_assume_role.json
}

data "aws_iam_policy_document" "ecs_task_msk" {
  statement {
    actions = [
      "kafka-cluster:Connect",
      "kafka-cluster:DescribeCluster",
      "kafka-cluster:ReadData",
      "kafka-cluster:WriteData",
      "kafka-cluster:CreateTopic",
      "kafka-cluster:DescribeTopic",
    ]
    resources = ["*"] # scope to the specific cluster/topic ARNs in a real hardening pass
  }
}

resource "aws_iam_role_policy" "ecs_task_msk" {
  name   = "${var.name_prefix}-ecs-task-msk"
  role   = aws_iam_role.ecs_task.id
  policy = data.aws_iam_policy_document.ecs_task_msk.json
}

# ---------------------------------------------------------------------------
# Per-service environment — mirrors docker-compose.yml's env vars, with AWS
# endpoints substituted for container DNS names. NOTE (see README): MSK
# Serverless requires SASL/IAM auth, which is NOT what the application code's
# spring.kafka.* config currently does (it's PLAINTEXT, matching local
# docker-compose) — pointing KAFKA_BOOTSTRAP_SERVERS at MSK alone is not
# sufficient; each service's application.yml would need SASL_SSL + the
# software.amazon.msk:aws-msk-iam-auth library added. Flagged, not silently
# assumed to work.
# ---------------------------------------------------------------------------

locals {
  container_ports = {
    "identity-service" = 8081
    "core-service"     = 8082
    "hiring-service"   = 8083
    "talent-service"   = 8084
    "search-service"   = 8085
  }

  db_key_for_service = {
    "identity-service" = "identity"
    "core-service"     = "core"
    "hiring-service"   = "hiring"
    "talent-service"   = "talent"
  }

  common_secrets = {
    JWT_SECRET = module.secrets.jwt_secret_arn
  }

  service_env = {
    "identity-service" = {
      DB_HOST                 = module.rds.endpoints["identity"]
      DB_PORT                 = "5432"
      DB_NAME                 = "identity_db"
      DB_USER                 = "gurukul"
      REDIS_HOST              = module.elasticache.identity_redis_endpoint
      REDIS_PORT              = "6379"
      KAFKA_BOOTSTRAP_SERVERS = module.msk.bootstrap_brokers
      OAUTH2_REDIRECT_URI     = "https://app.example.com/oauth2/callback" # replace with the real frontend domain
    }
    "core-service" = {
      DB_HOST                 = module.rds.endpoints["core"]
      DB_PORT                 = "5432"
      DB_NAME                 = "core_db"
      DB_USER                 = "gurukul"
      KAFKA_BOOTSTRAP_SERVERS = module.msk.bootstrap_brokers
    }
    "hiring-service" = {
      DB_HOST                 = module.rds.endpoints["hiring"]
      DB_PORT                 = "5432"
      DB_NAME                 = "hiring_db"
      DB_USER                 = "gurukul"
      REDIS_HOST              = module.elasticache.cache_redis_endpoint
      REDIS_PORT              = "6379"
      KAFKA_BOOTSTRAP_SERVERS = module.msk.bootstrap_brokers
      CORE_SERVICE_URL        = "http://core-service.${var.name_prefix}.local:8082"
      TALENT_SERVICE_URL      = "http://talent-service.${var.name_prefix}.local:8084"
    }
    "talent-service" = {
      DB_HOST = module.rds.endpoints["talent"]
      DB_PORT = "5432"
      DB_NAME = "talent_db"
      DB_USER = "gurukul"
    }
    "search-service" = {
      ELASTICSEARCH_URIS      = "https://${module.opensearch.endpoint}"
      KAFKA_BOOTSTRAP_SERVERS = module.msk.bootstrap_brokers
    }
  }

  service_secrets = {
    "identity-service" = merge(local.common_secrets, { DB_PASSWORD = module.secrets.db_password_arns["identity"] })
    "core-service"     = merge(local.common_secrets, { DB_PASSWORD = module.secrets.db_password_arns["core"] })
    "hiring-service" = merge(local.common_secrets, {
      DB_PASSWORD      = module.secrets.db_password_arns["hiring"]
      INTERNAL_API_KEY = module.secrets.internal_api_key_arn
    })
    "talent-service" = {
      DB_PASSWORD      = module.secrets.db_password_arns["talent"]
      INTERNAL_API_KEY = module.secrets.internal_api_key_arn
      JWT_SECRET       = module.secrets.jwt_secret_arn
    }
    "search-service" = {}
  }
}

module "service" {
  source   = "../../modules/ecs-service"
  for_each = var.service_images

  name_prefix                    = var.name_prefix
  service_name                   = each.key
  container_port                 = local.container_ports[each.key]
  image_uri                      = each.value
  environment                    = local.service_env[each.key]
  secrets                        = local.service_secrets[each.key]
  vpc_id                         = module.network.vpc_id
  private_subnet_ids             = module.network.private_subnet_ids
  ecs_security_group_id          = module.network.ecs_security_group_id
  cluster_id                     = aws_ecs_cluster.this.id
  service_discovery_namespace_id = aws_service_discovery_private_dns_namespace.this.id
  execution_role_arn             = aws_iam_role.ecs_execution.arn
  task_role_arn                  = aws_iam_role.ecs_task.arn
}

# ---------------------------------------------------------------------------
# Public entry point
# ---------------------------------------------------------------------------
module "alb" {
  source                = "../../modules/alb"
  name_prefix           = var.name_prefix
  vpc_id                = module.network.vpc_id
  public_subnet_ids     = module.network.public_subnet_ids
  alb_security_group_id = module.network.alb_security_group_id
  target_group_arns     = { for k, m in module.service : k => m.target_group_arn }
}
