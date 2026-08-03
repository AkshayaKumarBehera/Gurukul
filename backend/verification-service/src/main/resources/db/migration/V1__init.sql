CREATE SCHEMA IF NOT EXISTS verification;

CREATE TABLE verification.verification_requests (
    id                  uuid PRIMARY KEY,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    deleted_at          timestamptz,
    candidate_profile_id uuid NOT NULL,
    candidate_user_id   uuid NOT NULL,
    document_id         uuid NOT NULL,
    document_type       varchar(30) NOT NULL,
    subject_type        varchar(30) NOT NULL,
    subject_id          uuid,
    status              varchar(30) NOT NULL DEFAULT 'PENDING',
    reviewed_by         uuid,
    reviewed_at         timestamptz,
    rejection_reason    text
);
CREATE INDEX ix_verification_requests_status ON verification.verification_requests (status) WHERE deleted_at IS NULL;
CREATE INDEX ix_verification_requests_candidate ON verification.verification_requests (candidate_profile_id) WHERE deleted_at IS NULL;

CREATE TABLE verification.verification_request_status_history (
    id                      bigserial PRIMARY KEY,
    verification_request_id uuid NOT NULL REFERENCES verification.verification_requests(id) ON DELETE CASCADE,
    from_status             varchar(30),
    to_status               varchar(30) NOT NULL,
    changed_by              uuid,
    changed_at              timestamptz NOT NULL DEFAULT now(),
    note                    text
);
