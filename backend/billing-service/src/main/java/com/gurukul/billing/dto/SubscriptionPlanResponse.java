package com.gurukul.billing.dto;

import com.gurukul.billing.entity.SubscriptionPlan;

import java.util.UUID;

public record SubscriptionPlanResponse(
        UUID id,
        String name,
        String tier,
        long priceMonthlyMinorUnits,
        long priceAnnualMinorUnits,
        String currency,
        Integer maxActiveRequisitions,
        Integer maxRecruiterSeats,
        String featureFlags,
        boolean isActive) {

    public static SubscriptionPlanResponse from(SubscriptionPlan plan) {
        return new SubscriptionPlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getTier(),
                plan.getPriceMonthlyMinorUnits(),
                plan.getPriceAnnualMinorUnits(),
                plan.getCurrency(),
                plan.getMaxActiveRequisitions(),
                plan.getMaxRecruiterSeats(),
                plan.getFeatureFlags(),
                plan.isActive());
    }
}
