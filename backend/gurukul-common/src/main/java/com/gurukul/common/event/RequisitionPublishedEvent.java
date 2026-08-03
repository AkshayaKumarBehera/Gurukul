package com.gurukul.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code hiring.requisition-published} by hiring-service,
 * consumed by search-service's indexer. Lives in gurukul-common (not
 * hiring-service's own module) so search-service depends on this shared
 * contract, not on hiring-service's business-logic module directly.
 */
public record RequisitionPublishedEvent(
        UUID requisitionId,
        String title,
        String subject,
        String engagementType,
        String roleCategory,
        UUID institutionId,
        String institutionName,
        String city,
        String state,
        Instant publishedAt) {
}
