package com.gurukul.api.hiring.dto;

import com.gurukul.api.hiring.entity.EligibilityBody;
import com.gurukul.api.hiring.entity.EngagementType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record RequisitionRequest(
        UUID campusId,
        @NotNull(message = "Job title is required") UUID jobTitleId,
        @NotNull(message = "Engagement type is required") EngagementType engagementType,
        String subject,
        EligibilityBody eligibilityBody,
        String minQualification,
        String description,
        @Min(value = 1, message = "At least one vacancy is required") int vacanciesCount) {
}
