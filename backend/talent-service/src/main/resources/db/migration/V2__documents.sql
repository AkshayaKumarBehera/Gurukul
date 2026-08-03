-- Candidate-uploaded documents (resume, degree certificate, ID proof, etc.)
-- File bytes live in object storage (MinIO locally / S3 in prod); this table
-- only tracks the object-store key and best-effort text-extraction outcome.

CREATE TABLE talent.documents (
    id                  uuid PRIMARY KEY,
    created_at          timestamptz NOT NULL DEFAULT now(),
    updated_at          timestamptz NOT NULL DEFAULT now(),
    deleted_at          timestamptz,
    candidate_id        uuid NOT NULL REFERENCES talent.candidate_profiles(id),
    document_type       varchar(30) NOT NULL,
    file_key            varchar(500) NOT NULL,
    original_filename   varchar(255) NOT NULL,
    content_type        varchar(100) NOT NULL,
    size_bytes          bigint NOT NULL,
    extraction_status   varchar(30) NOT NULL DEFAULT 'PENDING',
    extracted_text      text,
    extracted_at        timestamptz
);

CREATE INDEX ix_documents_candidate ON talent.documents (candidate_id) WHERE deleted_at IS NULL;
