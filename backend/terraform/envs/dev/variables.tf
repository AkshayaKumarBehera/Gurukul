variable "name_prefix" {
  type        = string
  default     = "gurukul-dev"
  description = "Prefixes every resource name — change per environment (gurukul-dev, gurukul-staging, ...)."
}

variable "aws_region" {
  type    = string
  default = "ap-south-1" # Mumbai — closest to the platform's India-focused institution data; change freely
}

variable "service_images" {
  type        = map(string)
  description = <<-EOT
    Full image URI per service (repo_url:tag), e.g. from the ecr module's
    output after `docker push`. No default — must be supplied, since there's
    no image pushed anywhere yet from this environment.
  EOT
}
