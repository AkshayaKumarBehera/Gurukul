package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationChannel;
import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.comms.template.NotificationTemplates;
import com.gurukul.common.event.ApplicationStatusChangedEvent;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes {@code hiring.application-status-changed} and sends a generic,
 * dashboard-pointing email — see {@link NotificationTemplates}'s Javadoc for
 * why this can't be more specific: the event carries only
 * {@code applicationId, requisitionId, candidateUserId, fromStatus, toStatus,
 * changedAt}, no candidate name/email or requisition title.
 *
 * <p>TODO / known gap, stated plainly rather than silently worked around:
 * {@code recipientAddress} below is a PLACEHOLDER derived from
 * {@code candidateUserId}, not a real email address. This event doesn't
 * carry the candidate's actual contact details, and resolving them would
 * require an identity-service lookup by user id — no such client exists yet
 * in this backend pass. A {@link NotificationLog} row is still written on
 * every attempt so the audit trail is meaningful, but the
 * {@code recipientAddress} column is not a real deliverable address until
 * that lookup is built.
 *
 * <p>Email is the only channel fired for this event type (and the other two
 * consumers) — a deliberate MVP scope choice, not an attempt to guess which
 * event types should also fire SMS.
 *
 * <p>Never throws out of the listener: a failed send is a normal, loggable
 * outcome recorded as {@link NotificationStatus#FAILED}, not a
 * consumer-crashing exception — Kafka would otherwise redeliver forever with
 * no useful recovery path.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApplicationStatusChangedConsumer {

    private final NotificationSender notificationSender;
    private final NotificationLogRepository notificationLogRepository;

    @KafkaListener(topics = KafkaTopics.APPLICATION_STATUS_CHANGED, groupId = "comms-service")
    public void onApplicationStatusChanged(ApplicationStatusChangedEvent event) {
        String subject = NotificationTemplates.applicationStatusChangedSubject(event);
        String body = NotificationTemplates.applicationStatusChangedBody(event);
        // Placeholder only — see class Javadoc TODO above: no identity-service
        // lookup exists yet to resolve candidateUserId to a real email address.
        String placeholderRecipientAddress = event.candidateUserId() + "@placeholder.gurukul.example.com";

        NotificationSender.SendResult result;
        try {
            result = notificationSender.sendEmail(placeholderRecipientAddress, subject, body);
        } catch (Exception e) {
            log.error("Unexpected exception sending application-status-changed notification for application {}",
                    event.applicationId(), e);
            result = new NotificationSender.SendResult(false, null, e.getMessage());
        }

        NotificationLog logRow = NotificationLog.builder()
                .recipientUserId(event.candidateUserId())
                .channel(NotificationChannel.EMAIL)
                .eventType("APPLICATION_STATUS_CHANGED")
                .sourceEventId(event.applicationId())
                .recipientAddress(placeholderRecipientAddress)
                .subject(subject)
                .status(result.success() ? NotificationStatus.SENT : NotificationStatus.FAILED)
                .providerMessageId(result.providerMessageId())
                .errorMessage(result.errorMessage())
                .sentAt(Instant.now())
                .build();
        notificationLogRepository.save(logRow);

        if (!result.success()) {
            log.warn("Notification send FAILED for application {}: {}", event.applicationId(), result.errorMessage());
        }
    }
}
