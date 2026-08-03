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
 * One Razorpay payment attempt against a subscription's invoice/order.
 * {@code subscription} is a real {@code @ManyToOne} (same database);
 * {@code institutionId} is denormalized from it purely for query
 * convenience (list a payment history by institution without a join).
 * Amounts are stored in Razorpay's own minor-unit representation (paise for
 * INR) as {@code long} — never a float — to avoid rounding entirely.
 */
@Getter
@Setter
@Entity
@Table(name = "payments", schema = "billing")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Payment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subscription_id", nullable = false)
    private Subscription subscription;

    @Column(name = "institution_id", nullable = false)
    private UUID institutionId;

    @Column(name = "amount_minor_units", nullable = false)
    private long amountMinorUnits;

    @Column(nullable = false)
    private String currency;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "razorpay_order_id", nullable = false)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id")
    private String razorpayPaymentId;

    @Builder.Default
    @Column(name = "razorpay_signature_verified", nullable = false)
    private boolean razorpaySignatureVerified = false;

    /** "card"/"upi"/etc, as reported by the webhook payload. */
    private String method;

    @Column(name = "failure_reason", columnDefinition = "text")
    private String failureReason;

    @Column(name = "paid_at")
    private Instant paidAt;
}
