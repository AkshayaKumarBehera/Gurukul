package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationChannel;
import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.comms.template.NotificationTemplates;
import com.gurukul.common.event.DocumentVerificationCompleted;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes {@code verification.document-verification-completed} and notifies
 * the candidate of the approve/reject outcome (with rejection reason, when
 * present) — see {@link NotificationTemplates}.
 *
 * <p>Same placeholder-recipient-address caveat as
 * {@link ApplicationStatusChangedConsumer}: {@code recipientAddress} is
 * derived from {@code candidateUserId}, not looked up from identity-service
 * (no such client exists yet). A {@link NotificationLog} row is still written
 * on every attempt.
 *
 * <p>Never throws out of the listener — see
 * {@link ApplicationStatusChangedConsumer}'s Javadoc for why.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentVerificationCompletedConsumer {

    private final NotificationSender notificationSender;
    private final NotificationLogRepository notificationLogRepository;

    @KafkaListener(topics = KafkaTopics.DOCUMENT_VERIFICATION_COMPLETED, groupId = "comms-service")
    public void onDocumentVerificationCompleted(DocumentVerificationCompleted event) {
        String subject = NotificationTemplates.documentVerificationCompletedSubject(event);
        String body = NotificationTemplates.documentVerificationCompletedBody(event);
        // Placeholder only — no identity-service lookup exists yet to resolve
        // candidateUserId to a real email address.
        String placeholderRecipientAddress = event.candidateUserId() + "@placeholder.gurukul.example.com";

        NotificationSender.SendResult result;
        try {
            result = notificationSender.sendEmail(placeholderRecipientAddress, subject, body);
        } catch (Exception e) {
            log.error("Unexpected exception sending document-verification-completed notification for request {}",
                    event.verificationRequestId(), e);
            result = new NotificationSender.SendResult(false, null, e.getMessage());
        }

        NotificationLog logRow = NotificationLog.builder()
                .recipientUserId(event.candidateUserId())
                .channel(NotificationChannel.EMAIL)
                .eventType("DOCUMENT_VERIFICATION_COMPLETED")
                .sourceEventId(event.verificationRequestId())
                .recipientAddress(placeholderRecipientAddress)
                .subject(subject)
                .status(result.success() ? NotificationStatus.SENT : NotificationStatus.FAILED)
                .providerMessageId(result.providerMessageId())
                .errorMessage(result.errorMessage())
                .sentAt(Instant.now())
                .build();
        notificationLogRepository.save(logRow);

        if (!result.success()) {
            log.warn("Notification send FAILED for verification request {}: {}",
                    event.verificationRequestId(), result.errorMessage());
        }
    }
}
