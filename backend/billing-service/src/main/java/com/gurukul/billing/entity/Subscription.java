package com.gurukul.billing.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

/**
 * A billing-service-owned subscription. {@code institutionId} is a plain
 * UUID with no FK — core-service owns the institutions table in its own
 * database, unreachable by foreign key from here (same denormalization
 * convention as hiring-service's Requisition.institutionId). {@code plan} IS
 * a real JPA {@code @ManyToOne}, unlike institutionId, because
 * SubscriptionPlan lives in this same database.
 *
 * <p>"One live subscription per institution" (TRIALING/ACTIVE/PAST_DUE) is
 * enforced by a partial unique index in the Flyway migration
 * (ux_subscriptions_institution_active), not just in application code.
 */
@Getter
@Setter
@Entity
@Table(name = "subscriptions", schema = "billing")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Subscription extends BaseEntity {

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private SubscriptionPlan plan;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubscriptionStatus status = SubscriptionStatus.TRIALING;

    @Column(name = "current_period_start")
    private Instant currentPeriodStart;

    @Column(name = "current_period_end")
    private Instant currentPeriodEnd;

    @Column(name = "razorpay_subscription_id", unique = true)
    private String razorpaySubscriptionId;

    @Column(name = "razorpay_customer_id")
    private String razorpayCustomerId;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Column(name = "cancel_reason", columnDefinition = "text")
    private String cancelReason;
}
