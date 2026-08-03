package com.gurukul.billing.dto;

public record PlanLimitCheckResponse(boolean allowed, String reason) {
}
