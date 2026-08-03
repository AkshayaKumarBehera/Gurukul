package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.InterviewStatus;
import jakarta.validation.constraints.NotNull;

/** {@code feedback} is meaningful for COMPLETED; {@code note} is a short reason logged to history either way. */
public record InterviewStatusUpdateRequest(
        @NotNull(message = "Status is required") InterviewStatus status,
        String feedback,
        String note) {
}
