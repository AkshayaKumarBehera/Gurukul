terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

# One instantiation of this module = one microservice: task definition,
# Fargate service, target group (for the ALB), a CloudWatch log group, and
# a Cloud Map service-discovery entry (so e.g. hiring-service can resolve
# "core-service.gurukul.local" for its CoreServiceClient/TalentServiceClient
# calls instead of hardcoding an ALB path — internal service-to-service
# traffic never goes through the public ALB at all, matching /internal/**
# never being routed there).
#
# desired_count = 1, no autoscaling policy — matches "get the topology
# right, don't over-invest for a demo." A production pass would add an
# aws_appautoscaling_target/policy keyed on CPU or request count per
# service and raise desired_count to >= 2 for actual availability.

variable "name_prefix" { type = string }
variable "service_name" { type = string } # e.g. "hiring-service"
variable "container_port" { type = number }
variable "cpu" {
  type    = number
  default = 256
}
variable "memory" {
  type    = number
  default = 512
}
variable "image_uri" { type = string }
variable "environment" {
  type    = map(string)
  default = {}
}
variable "secrets" {
  type    = map(string) # env var name -> Secrets Manager ARN
  default = {}
}
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "ecs_security_group_id" { type = string }
variable "cluster_id" { type = string }
variable "service_discovery_namespace_id" { type = string }
variable "execution_role_arn" { type = string }
variable "task_role_arn" { type = string }
variable "health_check_path" {
  type    = string
  default = "/actuator/health"
}

resource "aws_cloudwatch_log_group" "this" {
  name              = "/ecs/${var.name_prefix}/${var.service_name}"
  retention_in_days = 14
}

resource "aws_ecs_task_definition" "this" {
  family                   = "${var.name_prefix}-${var.service_name}"
  requires_compatibilities = ["FARGATE"]
  network_mode             = "awsvpc"
  cpu                      = var.cpu
  memory                   = var.memory
  execution_role_arn       = var.execution_role_arn
  task_role_arn            = var.task_role_arn

  container_definitions = jsonencode([{
    name      = var.service_name
    image     = var.image_uri
    essential = true
    portMappings = [{
      containerPort = var.container_port
      protocol      = "tcp"
    }]
    environment = [for k, v in var.environment : { name = k, value = v }]
    secrets     = [for k, arn in var.secrets : { name = k, valueFrom = arn }]
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = aws_cloudwatch_log_group.this.name
        "awslogs-region"        = data.aws_region.current.name
        "awslogs-stream-prefix" = var.service_name
      }
    }
  }])
}

data "aws_region" "current" {}

resource "aws_service_discovery_service" "this" {
  name = var.service_name

  dns_config {
    namespace_id = var.service_discovery_namespace_id
    dns_records {
      ttl  = 10
      type = "A"
    }
    routing_policy = "MULTIVALUE"
  }
}

resource "aws_lb_target_group" "this" {
  name        = "${var.name_prefix}-${var.service_name}-tg"
  port        = var.container_port
  protocol    = "HTTP"
  vpc_id      = var.vpc_id
  target_type = "ip"

  health_check {
    path                = var.health_check_path
    healthy_threshold   = 2
    unhealthy_threshold = 3
    interval            = 15
    timeout             = 5
  }
}

resource "aws_ecs_service" "this" {
  name            = "${var.name_prefix}-${var.service_name}"
  cluster         = var.cluster_id
  task_definition = aws_ecs_task_definition.this.arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets         = var.private_subnet_ids
    security_groups = [var.ecs_security_group_id]
  }

  load_balancer {
    target_group_arn = aws_lb_target_group.this.arn
    container_name   = var.service_name
    container_port   = var.container_port
  }

  service_registries {
    registry_arn = aws_service_discovery_service.this.arn
  }
}

output "target_group_arn" { value = aws_lb_target_group.this.arn }
output "service_discovery_arn" { value = aws_service_discovery_service.this.arn }
