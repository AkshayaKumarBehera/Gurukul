package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.RequisitionStatus;
import jakarta.validation.constraints.NotNull;

/**
 * For every transition except DRAFT/PENDING_APPROVAL -> PUBLISHED, which stays
 * on the dedicated {@code /requisitions/{id}/publish} endpoint so BR-04's
 * verification check lives in exactly one place.
 */
public record RequisitionStatusUpdateRequest(
        @NotNull(message = "Status is required") RequisitionStatus status) {
}
