output "gateway_url" {
  description = "Public ALB DNS name — the single entry point, equivalent to the local gateway on :8080"
  value       = "http://${module.alb.dns_name}"
}

output "ecr_repository_urls" {
  value = module.ecr.repository_urls
}

output "rds_endpoints" {
  value = module.rds.endpoints
}

output "kafka_bootstrap_brokers" {
  value = module.msk.bootstrap_brokers
}

output "opensearch_endpoint" {
  value = module.opensearch.endpoint
}
