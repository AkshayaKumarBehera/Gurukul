package com.gurukul.api.hiring.event;

import java.time.Instant;
import java.util.UUID;

/** Published to {@code hiring.requisition-published} — consumed by the Search module's indexer. */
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
