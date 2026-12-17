# Gurukul

A full-stack recruitment platform for education-sector hiring (colleges, engineering, medical/nursing) — job search and applications for candidates, an ATS pipeline for institutions, and platform administration.

## Structure

This is a monorepo:

- **Frontend** (repo root) — Next.js 16 (App Router), TypeScript, Redux Toolkit, React Query, shadcn/ui on Base UI, Tailwind v4. Four role-based portals:
  - **Candidate** (`/dashboard`, `/jobs`, `/applications`, ...) — job search, applications, profile, resume/document upload.
  - **Employer** (`/employer`) — institution-level oversight: requisitions, subscription/billing.
  - **Recruiter** (`/recruiter`) — day-to-day ATS pipeline: candidate status, interview scheduling, bulk actions.
  - **Admin** (`/admin`) — platform-wide oversight: institutions, users, document verification queue.
- **Backend** (`backend/`) — multi-module Maven reactor, 8 independently-deployable Spring Boot microservices behind an nginx gateway:
  - `identity-service` — auth, JWT issuance, OAuth2, roles.
  - `core-service` — institutions, campuses.
  - `hiring-service` — the ATS core: requisitions, applications, interviews, state machines.
  - `talent-service` — candidate profiles, education, credentials, document uploads (S3/MinIO + Apache Tika text extraction).
  - `search-service` — Elasticsearch job search + rule/embedding hybrid resume matching.
  - `comms-service` — email/SMS notifications (AWS SES/SNS in production, Mailpit locally).
  - `verification-service` — manual-assisted document verification workflow.
  - `billing-service` — subscription plans and Razorpay payments.
  - `gurukul-common` — shared library (JWT validation, event contracts, base entities).

Cross-service coordination uses Kafka events for async/eventual-consistency flows and short-timeout synchronous HTTP for read-time enrichment, gated by a shared internal API key on `/internal/**` endpoints (never routed through the public gateway).

## Running locally

```bash
# Backend — full stack via Docker Compose (Postgres, Redis, Kafka, Elasticsearch, MinIO, Mailpit, all 8 services + gateway)
cd backend
docker compose up -d --build

# Frontend
npm install
npm run dev
```

The frontend talks to the backend through the gateway at `http://localhost:8080/api/v1` (see `.env.local`).

See `backend/terraform/README.md` for infrastructure details.

## Author

**Akshaya Kumar Behera**, Agentic Commerce & AI/ML Architect. [GitHub](https://github.com/AkshayaKumarBehera) · [LinkedIn](https://www.linkedin.com/in/akshaya-kumar-behera/)

## License

Released under the [MIT License](LICENSE).
