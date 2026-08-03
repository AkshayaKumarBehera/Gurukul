package com.gurukul.api.talent.dto;

import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProfileUpdateRequest(
        @Size(min = 4, max = 200, message = "Headline must be between 4 and 200 characters") String headline,
        String summary,
        String currentLocation,
        Integer noticePeriodDays,
        BigDecimal expectedSalaryMin,
        BigDecimal expectedSalaryMax) {
}
