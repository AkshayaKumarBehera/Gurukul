# Gurukul API

Backend for the Gurukul education recruitment platform (Prompt 10 of the
product definition series) — Spring Boot 3.4 / Java 21, covering the same
candidate journey the Next.js frontend (`../`, Prompt 9) already implements
against local mock data.

## Stack

Spring Boot · Java 21 · PostgreSQL (Flyway-migrated) · Redis · Kafka ·
Elasticsearch · JWT (custom) · OAuth2 (Google login) · springdoc-openapi
(Swagger UI) · Docker.

## Run everything with Docker Compose

```bash
docker compose up -d --build
```

Brings up Postgres, Redis, Kafka (KRaft mode), Elasticsearch, and the app
itself, wired together on one network. Health-gated startup — the app
container waits for every dependency to report healthy first.

- API: http://localhost:8080/api/v1
- Swagger UI: http://localhost:8080/swagger-ui.html
- Health: http://localhost:8080/actuator/health

Host-mapped ports are deliberately non-default (5433, 6380, 9093, 9201) to
avoid colliding with anything else already running on your machine; the
containers still talk to each other internally on the standard ports.

## Run locally against Docker-Compose infra (no app container)

```bash
docker compose up -d postgres redis kafka elasticsearch
./mvnw spring-boot:run
```

Useful for iterating on the app with hot reload while the infra stays in
containers. The default `application.yml` values already point at the
Compose-mapped host ports above.

## Tests

```bash
./mvnw test      # fast unit tests only (Mockito, no containers) — AuthServiceTest, ApplicationServiceTest
./mvnw verify     # + EndToEndFlowIT: real Postgres/Redis/Kafka/Elasticsearch via Testcontainers
```

`verify` needs Docker running — Testcontainers launches its own disposable
containers per test run, separate from the `docker-compose.yml` stack above.
`EndToEndFlowIT` drives the whole candidate journey over real HTTP: signup →
create/publish a requisition (BR-04 checked) → apply (BR-02 checked) →
status update → refresh-token rotation with reuse detection → Kafka event →
Elasticsearch search hit.

## What's here vs. what isn't

**Built**: signup/login/JWT/refresh-rotation, Google OAuth2 login wiring,
institutions, job-title taxonomy (seeded), requisitions (create/publish,
BR-04 enforced), applications (apply/list/status-transition, BR-02
enforced, full stage history), candidate profile (+education+credentials),
Elasticsearch-backed job search fed by a Kafka consumer reacting to
`requisition.published` (no CDC pipeline, per the Architecture doc's
reasoning), Redis-backed job-list caching and refresh-token store, global
exception handling, request-correlation-ID logging, Swagger/OpenAPI.

**Not built:** comms-service
(a log-line consumer stands in for it), verification-service, billing,
Admin/Recruiter-facing endpoints, real Google OAuth2 credentials (the
registration uses a placeholder client-id/secret so the app boots and the
redirect flow is provably wired, but the handshake can't complete without
real credentials from Google Cloud Console).
