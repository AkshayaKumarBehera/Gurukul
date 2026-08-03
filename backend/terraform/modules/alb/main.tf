terraform {
  required_providers {
    aws = { source = "hashicorp/aws" }
  }
}

# Hand-mirrors backend/gateway/nginx.conf's path-based routing — the same
# routing decisions, just expressed as ALB listener rules instead of nginx
# location blocks. SECURITY: /internal/** must never appear as a listener
# rule here, same reasoning as nginx.conf — those endpoints are reachable
# service-to-service inside the VPC only (ECS tasks calling each other
# directly via Cloud Map/service discovery DNS, not through this public ALB).

variable "name_prefix" { type = string }
variable "vpc_id" { type = string }
variable "public_subnet_ids" { type = list(string) }
variable "alb_security_group_id" { type = string }
variable "target_group_arns" {
  type = map(string) # keys: identity-service, core-service, hiring-service, talent-service, search-service
}

resource "aws_lb" "this" {
  name               = "${var.name_prefix}-alb"
  internal           = false
  load_balancer_type = "application"
  security_groups    = [var.alb_security_group_id]
  subnets            = var.public_subnet_ids
  tags               = { Name = "${var.name_prefix}-alb" }
}

# No HTTPS/ACM certificate here — deliberately out of scope for this pass
# (see README); a production listener would be 443 with a cert from ACM and
# a 80->443 redirect, not a bare HTTP listener.
resource "aws_lb_listener" "http" {
  load_balancer_arn = aws_lb.this.arn
  port              = 80
  protocol          = "HTTP"

  default_action {
    type = "fixed-response"
    fixed_response {
      status_code  = "404"
      content_type = "text/plain"
      message_body = "not found"
    }
  }
}

locals {
  # (rule name, path patterns, target service key) — same shape as nginx.conf's
  # location blocks, in the same priority order (more specific first).
  routes = [
    { name = "institution-requisitions", paths = ["/api/v1/institutions/*/requisitions"], service = "hiring-service", priority = 10 },
    { name = "auth", paths = ["/api/v1/auth*"], service = "identity-service", priority = 20 },
    { name = "oauth2", paths = ["/oauth2*"], service = "identity-service", priority = 21 },
    { name = "login", paths = ["/login*"], service = "identity-service", priority = 22 },
    { name = "institutions", paths = ["/api/v1/institutions*"], service = "core-service", priority = 30 },
    { name = "campuses", paths = ["/api/v1/campuses*"], service = "core-service", priority = 31 },
    { name = "jobs", paths = ["/api/v1/jobs*"], service = "hiring-service", priority = 40 },
    { name = "requisitions", paths = ["/api/v1/requisitions*"], service = "hiring-service", priority = 41 },
    { name = "applications", paths = ["/api/v1/applications*"], service = "hiring-service", priority = 42 },
    { name = "job-titles", paths = ["/api/v1/job-titles*"], service = "hiring-service", priority = 43 },
    { name = "profile", paths = ["/api/v1/profile*"], service = "talent-service", priority = 50 },
    { name = "search", paths = ["/api/v1/search*"], service = "search-service", priority = 60 },
  ]
}

resource "aws_lb_listener_rule" "this" {
  for_each     = { for r in local.routes : r.name => r }
  listener_arn = aws_lb_listener.http.arn
  priority     = each.value.priority

  action {
    type             = "forward"
    target_group_arn = var.target_group_arns[each.value.service]
  }

  condition {
    path_pattern {
      values = each.value.paths
    }
  }
}

output "dns_name" { value = aws_lb.this.dns_name }
output "listener_arn" { value = aws_lb_listener.http.arn }
