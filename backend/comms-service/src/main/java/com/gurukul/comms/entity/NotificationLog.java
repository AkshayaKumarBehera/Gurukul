package com.gurukul.comms.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import java.util.UUID;

/**
 * Append-only audit log of every notification send attempt — deliberately
 * does NOT extend {@link com.gurukul.common.entity.BaseEntity}: this is a
 * write-once history record (bigserial PK, no {@code updatedAt}/
 * {@code deletedAt}), the same convention hiring-service's
 * {@code ApplicationStageHistory} follows, not a mutable entity.
 *
 * <p>Exactly one row is written per send attempt, with the outcome already
 * known ({@link NotificationStatus#SENT} or {@link NotificationStatus#FAILED})
 * — see {@link NotificationStatus}'s Javadoc for why there's no queued state.
 */
@Getter
@Setter
@Entity
@Table(name = "notification_log", schema = "comms")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_user_id", nullable = false)
    private UUID recipientUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", nullable = false)
    private NotificationChannel channel;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    /** The applicationId/interviewId/verificationRequestId that triggered this send — a support-lookup key. */
    @Column(name = "source_event_id", nullable = false)
    private UUID sourceEventId;

    /** Denormalized email or phone number at send time. */
    @Column(name = "recipient_address", nullable = false)
    private String recipientAddress;

    /** Email only — always null for SMS. */
    @Column(name = "subject")
    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private NotificationStatus status;

    /** SES/SNS message id on success. */
    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;
}
