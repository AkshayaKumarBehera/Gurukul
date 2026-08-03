package com.gurukul.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code hiring.application-submitted} by hiring-service's
 * {@code ApplicationService.apply()} — distinct from
 * {@link ApplicationStatusChangedEvent}, which only fires from status
 * *transitions* and never at creation time. Consumed by search-service's
 * resume-matching pipeline, which needs an answer eventually, not
 * synchronously, so this rides async rather than blocking apply()'s response.
 *
 * <p>The requisition's own scalar fields ride along denormalized (same
 * precedent as {@link RequisitionPublishedEvent}) so the matching consumer
 * never needs a callback to hiring-service just to read them.
 */
public record ApplicationSubmitted(
        UUID applicationId,
        UUID requisitionId,
        UUID candidateProfileId,
        UUID candidateUserId,
        String subject,
        String minQualification,
        String eligibilityBody,
        String roleCategory,
        String description,
        Instant submittedAt) {
}
