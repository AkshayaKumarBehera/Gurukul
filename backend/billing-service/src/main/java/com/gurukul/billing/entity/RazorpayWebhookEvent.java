package com.gurukul.billing.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * The idempotency ledger for Razorpay webhook deliveries. Razorpay redelivers
 * a webhook on any non-2xx response or timeout — {@code razorpayEventId}'s
 * UNIQUE constraint is what stops a redelivered {@code payment.captured}
 * event from double-processing a payment (see RazorpayWebhookService: the
 * insert is attempted BEFORE any processing, and a conflict is treated as an
 * idempotent no-op, never reprocessed).
 */
@Getter
@Setter
@Entity
@Table(name = "razorpay_webhook_events", schema = "billing")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RazorpayWebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "razorpay_event_id", nullable = false, unique = true)
    private String razorpayEventId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Builder.Default
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;

    /** Raw webhook JSON body, kept verbatim for audit/debugging/replays. */
    @Column(nullable = false, columnDefinition = "text")
    private String payload;
}
