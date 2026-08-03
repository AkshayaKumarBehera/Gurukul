package com.gurukul.billing.entity;

/**
 * Razorpay's own vocabulary, used directly with no translation layer — maps
 * 1:1 onto the {@code event} field of their webhook payloads (e.g.
 * {@code payment.captured}, {@code payment.failed}).
 */
public enum PaymentStatus {
    CREATED,
    AUTHORIZED,
    CAPTURED,
    FAILED,
    REFUNDED
}
