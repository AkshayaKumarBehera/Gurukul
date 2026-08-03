CREATE SCHEMA IF NOT EXISTS comms;

CREATE TABLE comms.notification_log (
    id                  bigserial PRIMARY KEY,
    recipient_user_id   uuid NOT NULL,
    channel             varchar(10) NOT NULL,
    event_type          varchar(60) NOT NULL,
    source_event_id     uuid NOT NULL,
    recipient_address   varchar(255) NOT NULL,
    subject             varchar(255),
    status              varchar(10) NOT NULL,
    provider_message_id varchar(255),
    error_message       text,
    sent_at             timestamptz NOT NULL DEFAULT now()
);

CREATE INDEX ix_notification_log_recipient ON comms.notification_log (recipient_user_id);
CREATE INDEX ix_notification_log_source_event ON comms.notification_log (source_event_id);
