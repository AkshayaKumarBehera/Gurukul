-- core-service's own database. No cross-schema foreign keys to iam or
-- hiring — institutions/campuses never referenced either in the monolith
-- either, so this is a straight copy of the CORE section of the monolith's
-- V1__init.sql.

CREATE SCHEMA IF NOT EXISTS core;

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
