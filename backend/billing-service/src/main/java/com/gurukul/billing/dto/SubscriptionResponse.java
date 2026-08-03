package com.gurukul.billing.dto;

import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionStatus;

import java.time.Instant;
import java.util.UUID;

public record SubscriptionResponse(
        UUID id,
        UUID institutionId,
        UUID planId,
        String planName,
        SubscriptionStatus status,
        Instant currentPeriodStart,
        Instant currentPeriodEnd,
        String razorpaySubscriptionId,
        String razorpayCustomerId,
        Instant cancelledAt,
        String cancelReason,
        /** The Razorpay hosted-checkout short URL for the frontend to redirect to — null once the subscription is no longer being newly created. */
        String checkoutUrl) {

    public static SubscriptionResponse from(Subscription subscription, String checkoutUrl) {
        return new SubscriptionResponse(
                subscription.getId(),
                subscription.getInstitutionId(),
                subscription.getPlan().getId(),
                subscription.getPlan().getName(),
                subscription.getStatus(),
                subscription.getCurrentPeriodStart(),
                subscription.getCurrentPeriodEnd(),
                subscription.getRazorpaySubscriptionId(),
                subscription.getRazorpayCustomerId(),
                subscription.getCancelledAt(),
                subscription.getCancelReason(),
                checkoutUrl);
    }
}
