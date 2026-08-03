package com.gurukul.api.hiring.dto;

import com.gurukul.api.hiring.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationStatusUpdateRequest(
        @NotNull(message = "Status is required") ApplicationStatus status,
        String note) {
}
