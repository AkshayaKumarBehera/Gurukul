package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;

public record ApplicationStatusUpdateRequest(
        @NotNull(message = "Status is required") ApplicationStatus status,
        String note) {
}
