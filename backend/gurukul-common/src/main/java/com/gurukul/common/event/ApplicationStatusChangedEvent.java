package com.gurukul.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code hiring.application-status-changed} by hiring-service.
 * In the full Architecture (Prompt 4), comms-service consumes this to fan
 * out notifications. No comms-service exists in this backend pass, so
 * today the only consumer is hiring-service's own
 * {@code hiring.notification.NotificationLogConsumer} — a log-only stand-in
 * for that future service.
 */
public record ApplicationStatusChangedEvent(
        UUID applicationId,
        UUID requisitionId,
        UUID candidateUserId,
        String fromStatus,
        String toStatus,
        Instant changedAt) {
}
