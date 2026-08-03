-- Phase 1 MVP: recruiter assignment + interview scheduling.
-- Requisition/Application status transitions are now validated in the
-- service layer (RequisitionStateMachine/ApplicationStateMachine) — no
-- schema change needed for that, the columns already existed.

ALTER TABLE hiring.requisitions ADD COLUMN assigned_recruiter_id uuid;

-- =====================================================================
-- Interviews
-- =====================================================================

CREATE TABLE hiring.interviews (
    id                uuid PRIMARY KEY,
    created_at        timestamptz NOT NULL DEFAULT now(),
    updated_at        timestamptz NOT NULL DEFAULT now(),
    deleted_at        timestamptz,
    -- No FK to hiring.requisitions/applications on purpose — an interview
    -- already belongs to an application, which belongs to a requisition;
    -- application_id is enough to reach both, requisition_id is kept
    -- alongside it purely to avoid a join on every list-by-requisition read.
    requisition_id    uuid NOT NULL,
    application_id    uuid NOT NULL REFERENCES hiring.applications(id),
    scheduled_at      timestamptz NOT NULL,
    duration_minutes  integer NOT NULL,
    mode              varchar(30) NOT NULL,
    location          varchar(500),
    meeting_link      varchar(500),
    status            varchar(30) NOT NULL DEFAULT 'SCHEDULED',
    feedback          text,
    scheduled_by      uuid NOT NULL
);

CREATE INDEX ix_interviews_application ON hiring.interviews (application_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_interviews_requisition ON hiring.interviews (requisition_id) WHERE deleted_at IS NULL;

-- Plain join table for the @ElementCollection of interviewer user ids — not
-- a FK to iam.users, since that table lives in identity-service's own
-- database now (same rationale as every other cross-service reference here).
CREATE TABLE hiring.interview_interviewers (
    interview_id  uuid NOT NULL REFERENCES hiring.interviews(id) ON DELETE CASCADE,
    user_id       uuid NOT NULL
);

CREATE INDEX ix_interview_interviewers_interview ON hiring.interview_interviewers (interview_id);

CREATE TABLE hiring.interview_status_history (
    id              bigserial PRIMARY KEY,
    interview_id    uuid NOT NULL REFERENCES hiring.interviews(id) ON DELETE CASCADE,
    from_status     varchar(30),
    to_status       varchar(30) NOT NULL,
    changed_by      uuid,
    changed_at      timestamptz NOT NULL DEFAULT now(),
    note            text
);
