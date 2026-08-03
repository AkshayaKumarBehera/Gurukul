-- Gurukul API — initial schema (Prompt 10).
-- A trimmed, backend-scoped subset of the full Database Design (Prompt 3):
-- four schemas (iam, core, hiring, talent) covering the candidate journey
-- this backend implements. Hibernate runs in ddl-auto=validate, so this
-- migration — not Hibernate — is the source of truth for the schema.

CREATE SCHEMA IF NOT EXISTS iam;
CREATE SCHEMA IF NOT EXISTS core;
CREATE SCHEMA IF NOT EXISTS hiring;
CREATE SCHEMA IF NOT EXISTS talent;

-- =====================================================================
-- IAM
-- =====================================================================

CREATE TABLE iam.users (
    id              uuid PRIMARY KEY,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    deleted_at      timestamptz,
    email           varchar(255) NOT NULL,
    password_hash   varchar(255),
    full_name       varchar(150) NOT NULL,
    status          varchar(30) NOT NULL DEFAULT 'ACTIVE',
    mfa_enabled     boolean NOT NULL DEFAULT false,
    oauth_provider  varchar(50)
);

CREATE UNIQUE INDEX ux_users_email_active ON iam.users (email) WHERE deleted_at IS NULL;

CREATE TABLE iam.user_roles (
    user_id uuid NOT NULL REFERENCES iam.users(id) ON DELETE CASCADE,
    role    varchar(30) NOT NULL,
    PRIMARY KEY (user_id, role)
);

-- =====================================================================
-- CORE
-- =====================================================================

CREATE TABLE core.institutions (
    id                   uuid PRIMARY KEY,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    deleted_at           timestamptz,
    legal_name           varchar(255) NOT NULL,
    display_name         varchar(255) NOT NULL,
    institution_type     varchar(50) NOT NULL,
    kyc_status           varchar(30) NOT NULL DEFAULT 'PENDING',
    verification_status  varchar(30) NOT NULL DEFAULT 'UNVERIFIED',
    website_url          varchar(500)
);

CREATE TABLE core.campuses (
    id              uuid PRIMARY KEY,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    deleted_at      timestamptz,
    institution_id  uuid NOT NULL REFERENCES core.institutions(id) ON DELETE CASCADE,
    name            varchar(255) NOT NULL,
    city            varchar(120),
    state           varchar(120),
    country         varchar(10) NOT NULL DEFAULT 'IN',
    timezone        varchar(60) NOT NULL DEFAULT 'Asia/Kolkata'
);

CREATE INDEX ix_campuses_institution ON core.campuses (institution_id) WHERE deleted_at IS NULL;

-- =====================================================================
-- HIRING — taxonomy + requisitions
-- =====================================================================

CREATE TABLE hiring.job_titles (
    id                        uuid PRIMARY KEY,
    created_at                timestamptz NOT NULL DEFAULT now(),
    updated_at                timestamptz NOT NULL DEFAULT now(),
    deleted_at                timestamptz,
    code                      varchar(100) NOT NULL UNIQUE,
    name                      varchar(150) NOT NULL,
    role_category             varchar(30) NOT NULL,
    default_eligibility_body  varchar(30)
);

CREATE TABLE hiring.requisitions (
    id                     uuid PRIMARY KEY,
    created_at             timestamptz NOT NULL DEFAULT now(),
    updated_at             timestamptz NOT NULL DEFAULT now(),
    deleted_at             timestamptz,
    institution_id         uuid NOT NULL REFERENCES core.institutions(id),
    campus_id              uuid REFERENCES core.campuses(id),
    job_title_id           uuid NOT NULL REFERENCES hiring.job_titles(id),
    engagement_type        varchar(30) NOT NULL,
    subject                varchar(150),
    eligibility_body       varchar(30) DEFAULT 'NONE',
    min_qualification      varchar(500),
    description            text,
    vacancies_count        integer NOT NULL DEFAULT 1,
    status                 varchar(30) NOT NULL DEFAULT 'DRAFT',
    requires_verification  boolean NOT NULL DEFAULT true,
    created_by             uuid NOT NULL REFERENCES iam.users(id),
    published_at           timestamptz,
    closed_at              timestamptz
);

CREATE INDEX ix_requisitions_institution_status ON hiring.requisitions (institution_id, status) WHERE deleted_at IS NULL;
CREATE INDEX ix_requisitions_status ON hiring.requisitions (status) WHERE deleted_at IS NULL;

CREATE TABLE hiring.requisition_status_history (
    id              bigserial PRIMARY KEY,
    requisition_id  uuid NOT NULL REFERENCES hiring.requisitions(id) ON DELETE CASCADE,
    from_status     varchar(30),
    to_status       varchar(30) NOT NULL,
    changed_by      uuid,
    changed_at      timestamptz NOT NULL DEFAULT now()
);

-- =====================================================================
-- TALENT
-- =====================================================================

CREATE TABLE talent.candidate_profiles (
    id                    uuid PRIMARY KEY,
    created_at            timestamptz NOT NULL DEFAULT now(),
    updated_at            timestamptz NOT NULL DEFAULT now(),
    deleted_at            timestamptz,
    user_id               uuid NOT NULL UNIQUE REFERENCES iam.users(id) ON DELETE CASCADE,
    headline              varchar(255),
    summary               text,
    current_location      varchar(255),
    notice_period_days    integer,
    expected_salary_min   numeric(12,2),
    expected_salary_max   numeric(12,2),
    profile_visibility    varchar(30) NOT NULL DEFAULT 'VISIBLE_TO_APPLIED'
);

CREATE TABLE talent.education_records (
    id                 uuid PRIMARY KEY,
    created_at         timestamptz NOT NULL DEFAULT now(),
    updated_at         timestamptz NOT NULL DEFAULT now(),
    deleted_at         timestamptz,
    candidate_id       uuid NOT NULL REFERENCES talent.candidate_profiles(id) ON DELETE CASCADE,
    degree             varchar(150) NOT NULL,
    field_of_study     varchar(150),
    institution_name   varchar(255) NOT NULL,
    start_year         smallint,
    end_year           smallint,
    grade              varchar(50),
    is_highest         boolean NOT NULL DEFAULT false
);

CREATE INDEX ix_education_candidate ON talent.education_records (candidate_id);

CREATE TABLE talent.credentials (
    id                   uuid PRIMARY KEY,
    created_at           timestamptz NOT NULL DEFAULT now(),
    updated_at           timestamptz NOT NULL DEFAULT now(),
    deleted_at           timestamptz,
    candidate_id         uuid NOT NULL REFERENCES talent.candidate_profiles(id) ON DELETE CASCADE,
    credential_type      varchar(100) NOT NULL,
    issuing_body         varchar(150),
    credential_number    varchar(100),
    issued_on            date,
    expires_on           date,
    verification_status  varchar(30) NOT NULL DEFAULT 'UNVERIFIED'
);

CREATE INDEX ix_credentials_candidate ON talent.credentials (candidate_id);

-- =====================================================================
-- HIRING — applications (depend on talent.candidate_profiles, above)
-- =====================================================================

CREATE TABLE hiring.applications (
    id              uuid PRIMARY KEY,
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now(),
    deleted_at      timestamptz,
    requisition_id  uuid NOT NULL REFERENCES hiring.requisitions(id),
    candidate_id    uuid NOT NULL REFERENCES talent.candidate_profiles(id),
    status          varchar(30) NOT NULL DEFAULT 'APPLIED',
    match_score     numeric(5,2),
    cover_note      text
);

-- BR-02: one *active* application per candidate per requisition — a
-- rejected/withdrawn one doesn't block re-application (Prompt 3 rationale).
CREATE UNIQUE INDEX ux_applications_active ON hiring.applications (requisition_id, candidate_id)
    WHERE status NOT IN ('REJECTED', 'WITHDRAWN') AND deleted_at IS NULL;

CREATE INDEX ix_applications_candidate ON hiring.applications (candidate_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_applications_requisition ON hiring.applications (requisition_id) WHERE deleted_at IS NULL;

CREATE TABLE hiring.application_stage_history (
    id              bigserial PRIMARY KEY,
    application_id  uuid NOT NULL REFERENCES hiring.applications(id) ON DELETE CASCADE,
    from_status     varchar(30),
    to_status       varchar(30) NOT NULL,
    changed_by      uuid,
    changed_at      timestamptz NOT NULL DEFAULT now(),
    note            text
);
