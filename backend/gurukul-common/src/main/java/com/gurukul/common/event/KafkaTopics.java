package com.gurukul.common.event;

/**
 * Topic names, matching the exchange/routing-key catalog from the System
 * Architecture doc (Prompt 4) — {@code hiring.events} there maps to one
 * topic per event type here, which is the more idiomatic Kafka shape.
 */
public final class KafkaTopics {

    public static final String REQUISITION_PUBLISHED = "hiring.requisition-published";
    public static final String APPLICATION_STATUS_CHANGED = "hiring.application-status-changed";

    /** The institution-admin signup saga (identity-service -> core-service -> identity-service). */
    public static final String INSTITUTION_ADMIN_SIGNUP_REQUESTED = "iam.institution-admin-signup-requested";
    public static final String INSTITUTION_LINKED_TO_ADMIN = "core.institution-linked-to-admin";

    /** Phase 1 MVP additions — resume matching, document verification, interview notifications. */
    public static final String APPLICATION_SUBMITTED = "hiring.application-submitted";
    public static final String DOCUMENT_UPLOADED = "talent.document-uploaded";
    public static final String DOCUMENT_VERIFICATION_COMPLETED = "verification.document-verification-completed";
    public static final String INTERVIEW_SCHEDULED = "hiring.interview-scheduled";

    private KafkaTopics() {
    }
}
