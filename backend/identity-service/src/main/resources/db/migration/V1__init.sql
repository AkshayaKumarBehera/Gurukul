-- identity-service's own database. No cross-database foreign keys —
-- institution_id is a plain, unenforced UUID set asynchronously by the
-- institution-admin signup saga (see InstitutionLinkedConsumer).

CREATE SCHEMA IF NOT EXISTS iam;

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
    oauth_provider  varchar(50),
    institution_id  uuid
);

CREATE UNIQUE INDEX ux_users_email_active ON iam.users (email) WHERE deleted_at IS NULL;
CREATE INDEX ix_users_institution ON iam.users (institution_id) WHERE institution_id IS NOT NULL;

CREATE TABLE iam.user_roles (
    user_id uuid NOT NULL REFERENCES iam.users(id) ON DELETE CASCADE,
    role    varchar(30) NOT NULL,
    PRIMARY KEY (user_id, role)
);
