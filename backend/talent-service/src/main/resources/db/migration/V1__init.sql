-- Fresh init for talent-service's own database, capturing the FINAL shape the
-- talent schema reached in legacy-monolith after V4 decoupled it from iam
-- (full_name/email denormalized, user_id no longer FK'd to iam.users — that
-- table doesn't even exist in this database). Hibernate runs in
-- ddl-auto=validate, so this migration — not Hibernate — is the source of
-- truth for the schema.

CREATE SCHEMA IF NOT EXISTS talent;

CREATE TABLE talent.candidate_profiles (
    id                    uuid PRIMARY KEY,
    created_at            timestamptz NOT NULL DEFAULT now(),
    updated_at            timestamptz NOT NULL DEFAULT now(),
    deleted_at            timestamptz,
    user_id               uuid NOT NULL UNIQUE,
    full_name             varchar(150) NOT NULL,
    email                 varchar(255) NOT NULL,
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
