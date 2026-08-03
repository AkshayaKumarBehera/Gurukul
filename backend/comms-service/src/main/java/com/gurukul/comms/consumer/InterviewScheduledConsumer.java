package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationChannel;
import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.comms.template.NotificationTemplates;
import com.gurukul.common.event.InterviewScheduled;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Consumes {@code hiring.interview-scheduled} and sends a real, specific
 * notification — unlike {@link ApplicationStatusChangedConsumer}, this event
 * carries {@code scheduledAt, mode, location, meetingLink}, enough detail for
 * a genuinely useful email body (see {@link NotificationTemplates}).
 *
 * <p>Same placeholder-recipient-address caveat as
 * {@link ApplicationStatusChangedConsumer}: {@code recipientAddress} is
 * derived from {@code candidateUserId}, not looked up from identity-service
 * (no such client exists yet). A {@link NotificationLog} row is still written
 * on every attempt.
 *
 * <p>Interviewer notifications ({@code interviewerUserIds}) are out of scope
 * for this pass — only the candidate is notified, matching the "future
 * refinement" scope note on interviewer notifications from the event's own
 * Javadoc.
 *
 * <p>Never throws out of the listener — see
 * {@link ApplicationStatusChangedConsumer}'s Javadoc for why.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class InterviewScheduledConsumer {

    private final NotificationSender notificationSender;
    private final NotificationLogRepository notificationLogRepository;

    @KafkaListener(topics = KafkaTopics.INTERVIEW_SCHEDULED, groupId = "comms-service")
    public void onInterviewScheduled(InterviewScheduled event) {
        String subject = NotificationTemplates.interviewScheduledSubject(event);
        String body = NotificationTemplates.interviewScheduledBody(event);
        // Placeholder only — no identity-service lookup exists yet to resolve
        // candidateUserId to a real email address.
        String placeholderRecipientAddress = event.candidateUserId() + "@placeholder.gurukul.example.com";

        NotificationSender.SendResult result;
        try {
            result = notificationSender.sendEmail(placeholderRecipientAddress, subject, body);
        } catch (Exception e) {
            log.error("Unexpected exception sending interview-scheduled notification for interview {}",
                    event.interviewId(), e);
            result = new NotificationSender.SendResult(false, null, e.getMessage());
        }

        NotificationLog logRow = NotificationLog.builder()
                .recipientUserId(event.candidateUserId())
                .channel(NotificationChannel.EMAIL)
                .eventType("INTERVIEW_SCHEDULED")
                .sourceEventId(event.interviewId())
                .recipientAddress(placeholderRecipientAddress)
                .subject(subject)
                .status(result.success() ? NotificationStatus.SENT : NotificationStatus.FAILED)
                .providerMessageId(result.providerMessageId())
                .errorMessage(result.errorMessage())
                .sentAt(Instant.now())
                .build();
        notificationLogRepository.save(logRow);

        if (!result.success()) {
            log.warn("Notification send FAILED for interview {}: {}", event.interviewId(), result.errorMessage());
        }
    }
}
