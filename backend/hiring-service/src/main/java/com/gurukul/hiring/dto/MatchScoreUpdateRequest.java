package com.gurukul.hiring.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record MatchScoreUpdateRequest(
        @NotNull(message = "matchScore is required")
        @DecimalMin(value = "0", message = "matchScore must be between 0 and 100")
        @DecimalMax(value = "100", message = "matchScore must be between 0 and 100")
        BigDecimal matchScore) {
}
