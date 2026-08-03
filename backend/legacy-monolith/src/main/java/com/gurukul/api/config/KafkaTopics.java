package com.gurukul.api.config;

/**
 * Topic names, matching the exchange/routing-key catalog from the System
 * Architecture doc (Prompt 4) — {@code hiring.events} there maps to one
 * topic per event type here, which is the more idiomatic Kafka shape.
 */
public final class KafkaTopics {

    public static final String REQUISITION_PUBLISHED = "hiring.requisition-published";
    public static final String APPLICATION_STATUS_CHANGED = "hiring.application-status-changed";

    private KafkaTopics() {
    }
}
