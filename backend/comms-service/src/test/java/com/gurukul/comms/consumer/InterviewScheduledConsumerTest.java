package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.common.event.InterviewScheduled;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InterviewScheduledConsumerTest {

    @Mock private NotificationSender notificationSender;
    @Mock private NotificationLogRepository notificationLogRepository;

    @InjectMocks
    private InterviewScheduledConsumer consumer;

    private UUID interviewId;
    private UUID applicationId;
    private UUID requisitionId;
    private UUID candidateUserId;

    @BeforeEach
    void setUp() {
        interviewId = UUID.randomUUID();
        applicationId = UUID.randomUUID();
        requisitionId = UUID.randomUUID();
        candidateUserId = UUID.randomUUID();
    }

    @Test
    void onInterviewScheduled_sendsAnEmailContainingTheMeetingLinkAndWritesASentLogRow() {
        InterviewScheduled event = new InterviewScheduled(
                interviewId, applicationId, requisitionId, candidateUserId,
                List.of(UUID.randomUUID()), Instant.parse("2026-08-01T09:30:00Z"),
                "ONLINE", null, "https://meet.example.com/abc123");

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(true, "local-dev-msg-1", null));

        consumer.onInterviewScheduled(event);

        verify(notificationSender).sendEmail(anyString(), anyString(),
                org.mockito.ArgumentMatchers.contains("https://meet.example.com/abc123"));

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getRecipientUserId()).isEqualTo(candidateUserId);
        assertThat(saved.getEventType()).isEqualTo("INTERVIEW_SCHEDULED");
        assertThat(saved.getSourceEventId()).isEqualTo(interviewId);
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(saved.getProviderMessageId()).isEqualTo("local-dev-msg-1");
    }

    @Test
    void onInterviewScheduled_writesAFailedLogRowWithErrorMessageWhenSendFails() {
        InterviewScheduled event = new InterviewScheduled(
                interviewId, applicationId, requisitionId, candidateUserId,
                List.of(), Instant.parse("2026-08-05T14:00:00Z"),
                "IN_PERSON", "Campus Block A, Room 204", null);

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(false, null, "invalid recipient address"));

        consumer.onInterviewScheduled(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(saved.getErrorMessage()).isEqualTo("invalid recipient address");
        assertThat(saved.getSourceEventId()).isEqualTo(interviewId);
    }
}
