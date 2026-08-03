package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.ApplicationStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record BulkApplicationStatusUpdateRequest(
        @NotEmpty(message = "At least one application id is required") List<UUID> applicationIds,
        @NotNull(message = "Status is required") ApplicationStatus status,
        String note) {
}
