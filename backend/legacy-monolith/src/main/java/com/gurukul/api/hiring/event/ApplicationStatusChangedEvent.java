package com.gurukul.api.hiring.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code hiring.application-status-changed} — in the full
 * Architecture (Prompt 4), comms-service consumes this to fan out
 * notifications. No comms module exists in this backend pass, so today
 * the only consumer is the logging one in the Search module package
 * (see NotificationLogConsumer), standing in for that future service.
 */
public record ApplicationStatusChangedEvent(
        UUID applicationId,
        UUID requisitionId,
        UUID candidateUserId,
        String fromStatus,
        String toStatus,
        Instant changedAt) {
}
