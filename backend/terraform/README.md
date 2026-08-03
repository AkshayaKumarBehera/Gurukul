# Gurukul AWS infrastructure — Terraform

> ⚠️ **NOT APPLIED. NEVER RUN AGAINST A REAL AWS ACCOUNT FROM THIS SESSION.**
> There are no AWS credentials or Terraform CLI in the environment this was
> written in. This is infrastructure-as-code for you to review and, if you
> choose, apply yourself with your own AWS account and credentials. Nothing
> here has been validated with `terraform plan`/`validate` against a real
> provider — review it as HCL, the way you'd review a pull request, before
> trusting it to provision anything.

## What this targets

The 5 services actually built and verified in `backend/` (`identity-service`,
`core-service`, `hiring-service`, `talent-service`, `search-service`), per
artifact #4's general AWS topology: ECS Fargate, RDS, ElastiCache,
OpenSearch Service, MSK, an Application Load Balancer, Secrets Manager. Not
modeled: `verification-service`, `billing`, `comms-service` — they don't
exist in the application code either.

## Layout

```
terraform/
  envs/dev/          # the only environment defined — copy for staging/prod
    main.tf           # wires every module together
    variables.tf, outputs.tf, terraform.tfvars.example, backend.tf
  modules/
    network/          # VPC, 2 AZs, 1 NAT gateway, layered security groups
    ecr/               # 5 image repos
    rds/                # 4x db.t4g.micro (identity/core/hiring/talent)
    elasticache/        # 2 Redis replication groups (identity, cache)
    opensearch/          # 1 domain, single node
    msk/                  # MSK Serverless (provisioned MSK commented as an alternative)
    ecs-service/           # reusable: one Fargate service + target group + Cloud Map entry
    alb/                    # public ALB, path-based routing mirroring gateway/nginx.conf
    secrets/                 # Secrets Manager: JWT secret, internal API key, DB passwords
```

## Deliberately out of scope for this pass

Matches "get the topology right, don't over-invest" rather than silently
under-delivering and hoping it doesn't matter:

- **No autoscaling** — every ECS service is `desired_count = 1`. A real
  deployment needs `aws_appautoscaling_target`/`policy` per service and
  `desired_count >= 2` for actual availability.
- **No multi-AZ** on RDS or the single NAT gateway — an AZ outage takes down
  the database in it and all private-subnet egress. `multi_az = true` per
  `aws_db_instance` and a second NAT gateway in the second AZ are the fixes.
- **No WAF**, no HTTPS/ACM certificate on the ALB (plain HTTP on :80) — a
  real deployment needs a cert, a 80→443 redirect, and a WAF ACL in front of
  the ALB at minimum.
- **No mTLS or service mesh** between services — internal calls
  (`hiring-service` → `core-service`/`talent-service`) rely on VPC-private
  networking + security-group segmentation + `InternalApiKeyFilter`, not
  mutual TLS. Fine for this stage; revisit if compliance requirements ever
  demand it.

## Real open risks — not glossed over

- **OpenSearch Service vs. Elasticsearch wire protocol**: OpenSearch forked
  from Elasticsearch after the 7.10 license change, and the two have
  diverged since. `search-service` uses
  `spring-boot-starter-data-elasticsearch` on Spring Boot 3.4, which targets
  the Elasticsearch **8.x** client protocol. Whether that client works
  cleanly against AWS OpenSearch Service (which is not Elasticsearch 8.x)
  is **not verified here** — check current AWS documentation or run a
  spike against a real OpenSearch domain before assuming `search-service`
  is portable to the `opensearch` module as-is. If it isn't, the
  alternative is Amazon's actual Elasticsearch-compatible offering
  (if/when available in your region) or self-hosting Elasticsearch on ECS.
- **MSK Serverless requires SASL/IAM authentication.** Every service's
  `application.yml` today configures Kafka the same way the local
  `docker-compose.yml` does — `PLAINTEXT`, no auth, matching a local Kafka
  container. Pointing `KAFKA_BOOTSTRAP_SERVERS` at an MSK Serverless
  cluster is **not sufficient by itself** — each service would additionally
  need `spring.kafka.security.protocol=SASL_SSL`,
  `spring.kafka.properties.sasl.mechanism=AWS_MSK_IAM`, and the
  `software.amazon.msk:aws-msk-iam-auth` library added to its `pom.xml`.
  This is an application-code change, not something Terraform alone
  resolves — flagged here rather than assumed to just work after `apply`.
- **RDS: 4 separate instances, not 1 instance with 4 databases.** Terraform
  has no native resource for creating a database inside an existing RDS
  instance — doing that cleanly needs the community `cyrilgdn/postgresql`
  provider, which connects into the instance *at apply time* and isn't
  reviewable as plain HCL (and can't be exercised at all in a
  no-credentials environment). Four `db.t4g.micro` instances is roughly
  **$50/month** vs. **~$13/month** for one instance with 4 logical
  databases — real money for a portfolio-scale project. This module
  defaults to the 4-instance form because it's the one you can actually
  read and trust from the HCL alone; switch to the single-instance
  approach yourself if the cost matters more than that reviewability.

## How to actually use this (if you choose to)

```bash
cd envs/dev
terraform init
terraform plan          # review everything before touching real infra
# First apply: creates the VPC/RDS/ElastiCache/OpenSearch/MSK/ECR (no
# service_images needed yet since nothing's been pushed to those repos).
terraform apply -target=module.ecr

# Build + push each service's image (from backend/, using each service's own
# Dockerfile — build context is the reactor root, see each Dockerfile's own
# comment):
docker build -f identity-service/Dockerfile -t <ecr-repo-url>:latest ..
docker push <ecr-repo-url>:latest
# ...repeat for core/hiring/talent/search-service...

cp terraform.tfvars.example terraform.tfvars   # fill in the real image URIs
terraform apply                                 # creates the ECS services + ALB
```

Cost note: even the minimal always-on set here (4 RDS instances, 2 Redis
nodes, 1 OpenSearch node, MSK Serverless, 1 NAT gateway, 5 Fargate tasks)
is a genuinely non-trivial monthly bill for something running 24/7 with no
real traffic. If this is only for demoing, `terraform destroy` between
sessions is the obvious mitigation — there's no persistent state here
you'd need to keep beyond what you're prepared to lose.
