-- hiring-service — initial schema.
-- Split out of the monolith's combined V1__init.sql (iam/core/hiring/talent
-- in one database). hiring-service owns its own database exclusively now;
-- institution/campus/candidate data that used to be live FKs into other
-- schemas is denormalized onto requisitions/applications instead, since
-- those tables live in core-service's and talent-service's own databases
-- and are no longer reachable by foreign key from here. Hibernate runs in
-- ddl-auto=validate, so this migration — not Hibernate — is the source of
-- truth for the schema.

CREATE SCHEMA IF NOT EXISTS hiring;

-- =====================================================================
-- Taxonomy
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

-- =====================================================================
-- Requisitions
-- =====================================================================

CREATE TABLE hiring.requisitions (
    id                                uuid PRIMARY KEY,
    created_at                        timestamptz NOT NULL DEFAULT now(),
    updated_at                        timestamptz NOT NULL DEFAULT now(),
    deleted_at                        timestamptz,
    -- No FK to core.institutions/core.campuses — those tables live in
    -- core-service's own database now. institution_id/campus_id are plain
    -- ids resolved and validated against core-service over HTTP at write
    -- time (CoreServiceClient); the *_name/*_type/*_city/*_state columns
    -- are what core-service answered at that moment, denormalized so reads
    -- never need a second network hop.
    institution_id                    uuid NOT NULL,
    institution_name                  varchar(255) NOT NULL,
    institution_type                  varchar(50) NOT NULL,
    institution_verification_status   varchar(30) NOT NULL,
    campus_id                         uuid,
    campus_city                       varchar(120),
    campus_state                      varchar(120),
    job_title_id                      uuid NOT NULL REFERENCES hiring.job_titles(id),
    engagement_type                   varchar(30) NOT NULL,
    subject                           varchar(150),
    eligibility_body                  varchar(30) DEFAULT 'NONE',
    min_qualification                 varchar(500),
    description                       text,
    vacancies_count                   integer NOT NULL DEFAULT 1,
    status                            varchar(30) NOT NULL DEFAULT 'DRAFT',
    requires_verification             boolean NOT NULL DEFAULT true,
    created_by                        uuid NOT NULL,
    published_at                      timestamptz,
    closed_at                         timestamptz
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
-- Applications
-- =====================================================================

CREATE TABLE hiring.applications (
    id                uuid PRIMARY KEY,
    created_at        timestamptz NOT NULL DEFAULT now(),
    updated_at        timestamptz NOT NULL DEFAULT now(),
    deleted_at        timestamptz,
    requisition_id    uuid NOT NULL REFERENCES hiring.requisitions(id),
    -- No FK to talent.candidate_profiles — that table lives in
    -- talent-service's own database now. candidate_id is the candidate
    -- profile's own primary key, resolved via TalentServiceClient's
    -- get-or-create call at apply() time; candidate_user_id/candidate_name
    -- are denormalized from that same response.
    candidate_id      uuid NOT NULL,
    candidate_user_id uuid NOT NULL,
    candidate_name    varchar(150) NOT NULL,
    status            varchar(30) NOT NULL DEFAULT 'APPLIED',
    match_score       numeric(5,2),
    cover_note        text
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
