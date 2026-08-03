package com.gurukul.billing.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

// NOTE: only @SuperBuilder participates in BaseEntity's shared builder chain
// (see BaseEntity's javadoc) — a plain @Builder here would generate a
// conflicting, unrelated builder class instead.

/**
 * A billable tier institutions subscribe to (e.g. STARTER/GROWTH/SCALE).
 * {@code tier} is a free-form string, not an enum — plans are a business
 * decision that can grow without a code deploy, unlike e.g. SubscriptionStatus.
 *
 * <p>{@code razorpayPlanId} is a deliberate addition beyond the original
 * field list: Razorpay's Subscriptions API requires a {@code plan_id} that
 * refers to a Plan resource created on Razorpay's own side (via their Plans
 * API or dashboard) — it cannot be our own local UUID. Until an operator
 * creates the matching Razorpay Plan and sets this column, SubscriptionService
 * falls back to this row's own id (see that class's javadoc for the caveat).
 */
@Getter
@Setter
@Entity
@Table(name = "subscription_plans", schema = "billing")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class SubscriptionPlan extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String tier;

    @Column(name = "price_monthly_minor_units", nullable = false)
    private long priceMonthlyMinorUnits;

    @Column(name = "price_annual_minor_units", nullable = false)
    private long priceAnnualMinorUnits;

    @Builder.Default
    @Column(nullable = false)
    private String currency = "INR";

    @Column(name = "max_active_requisitions")
    private Integer maxActiveRequisitions;

    @Column(name = "max_recruiter_seats")
    private Integer maxRecruiterSeats;

    /** App-serialized, comma-joined flags for this MVP pass — not real JSON parsing. */
    @Column(name = "feature_flags", columnDefinition = "text")
    private String featureFlags;

    @Column(name = "razorpay_plan_id")
    private String razorpayPlanId;

    @Builder.Default
    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
