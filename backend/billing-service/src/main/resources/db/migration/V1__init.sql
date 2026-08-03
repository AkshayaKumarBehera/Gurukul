-- billing-service — initial schema.
-- New service, owns the billing database exclusively — no other service
-- ever queries it directly. institution_id columns below are plain ids,
-- resolved/validated against core-service over HTTP where needed (no FK
-- possible into another service's database); plan_id / subscription_id are
-- real FKs since SubscriptionPlan/Subscription/Payment all live in this same
-- database. Hibernate runs in ddl-auto=validate, so this migration — not
-- Hibernate — is the source of truth for the schema.

CREATE SCHEMA IF NOT EXISTS billing;

-- =====================================================================
-- Subscription plans
-- =====================================================================

CREATE TABLE billing.subscription_plans (
    id                          uuid PRIMARY KEY,
    created_at                  timestamptz NOT NULL DEFAULT now(),
    updated_at                  timestamptz NOT NULL DEFAULT now(),
    deleted_at                  timestamptz,
    name                        varchar(150) NOT NULL UNIQUE,
    tier                        varchar(50) NOT NULL,
    price_monthly_minor_units   bigint NOT NULL,
    price_annual_minor_units    bigint NOT NULL,
    currency                    varchar(10) NOT NULL DEFAULT 'INR',
    max_active_requisitions     integer,
    max_recruiter_seats         integer,
    feature_flags               text,
    razorpay_plan_id            varchar(100),
    is_active                   boolean NOT NULL DEFAULT true
);

-- =====================================================================
-- Subscriptions
-- =====================================================================

CREATE TABLE billing.subscriptions (
    id                        uuid PRIMARY KEY,
    created_at                timestamptz NOT NULL DEFAULT now(),
    updated_at                timestamptz NOT NULL DEFAULT now(),
    deleted_at                timestamptz,
    institution_id            uuid NOT NULL,
    plan_id                   uuid NOT NULL REFERENCES billing.subscription_plans(id),
    status                    varchar(30) NOT NULL DEFAULT 'TRIALING',
    current_period_start      timestamptz,
    current_period_end        timestamptz,
    razorpay_subscription_id  varchar(100) UNIQUE,
    razorpay_customer_id      varchar(100),
    cancelled_at              timestamptz,
    cancel_reason             text
);

-- BR: one *live* subscription per institution — a cancelled one doesn't
-- block a new subscribe() call (mirrors hiring-service's BR-02 idiom for
-- "one active application per candidate per requisition" exactly).
CREATE UNIQUE INDEX ux_subscriptions_institution_active ON billing.subscriptions (institution_id)
    WHERE status IN ('TRIALING', 'ACTIVE', 'PAST_DUE') AND deleted_at IS NULL;

CREATE INDEX ix_subscriptions_institution ON billing.subscriptions (institution_id) WHERE deleted_at IS NULL;

CREATE TABLE billing.subscription_status_history (
    id              bigserial PRIMARY KEY,
    subscription_id uuid NOT NULL REFERENCES billing.subscriptions(id) ON DELETE CASCADE,
    from_status     varchar(30),
    to_status       varchar(30) NOT NULL,
    changed_by      uuid,
    changed_at      timestamptz NOT NULL DEFAULT now(),
    note            text
);

-- =====================================================================
-- Payments
-- =====================================================================

CREATE TABLE billing.payments (
    id                          uuid PRIMARY KEY,
    created_at                  timestamptz NOT NULL DEFAULT now(),
    updated_at                  timestamptz NOT NULL DEFAULT now(),
    deleted_at                  timestamptz,
    subscription_id             uuid NOT NULL REFERENCES billing.subscriptions(id),
    institution_id              uuid NOT NULL,
    amount_minor_units          bigint NOT NULL,
    currency                    varchar(10) NOT NULL,
    status                      varchar(30) NOT NULL DEFAULT 'CREATED',
    razorpay_order_id           varchar(100) NOT NULL,
    razorpay_payment_id         varchar(100),
    razorpay_signature_verified boolean NOT NULL DEFAULT false,
    method                      varchar(30),
    failure_reason              text,
    paid_at                     timestamptz
);

CREATE INDEX ix_payments_subscription ON billing.payments (subscription_id) WHERE deleted_at IS NULL;
CREATE INDEX ix_payments_institution ON billing.payments (institution_id) WHERE deleted_at IS NULL;
CREATE UNIQUE INDEX ux_payments_razorpay_order ON billing.payments (razorpay_order_id) WHERE deleted_at IS NULL;

-- =====================================================================
-- Razorpay webhook idempotency ledger
-- =====================================================================

CREATE TABLE billing.razorpay_webhook_events (
    id                bigserial PRIMARY KEY,
    razorpay_event_id varchar(100) NOT NULL UNIQUE,
    event_type        varchar(100) NOT NULL,
    received_at       timestamptz NOT NULL DEFAULT now(),
    processed_at      timestamptz,
    payload           text NOT NULL
);
