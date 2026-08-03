package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationChannel;
import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.common.event.ApplicationStatusChangedEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApplicationStatusChangedConsumerTest {

    @Mock private NotificationSender notificationSender;
    @Mock private NotificationLogRepository notificationLogRepository;

    @InjectMocks
    private ApplicationStatusChangedConsumer consumer;

    private UUID applicationId;
    private UUID requisitionId;
    private UUID candidateUserId;

    @BeforeEach
    void setUp() {
        applicationId = UUID.randomUUID();
        requisitionId = UUID.randomUUID();
        candidateUserId = UUID.randomUUID();
    }

    @Test
    void onApplicationStatusChanged_writesASentLogRowWhenSendSucceeds() {
        ApplicationStatusChangedEvent event = new ApplicationStatusChangedEvent(
                applicationId, requisitionId, candidateUserId, "SUBMITTED", "SHORTLISTED", Instant.now());

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(true, "ses-message-id-123", null));

        consumer.onApplicationStatusChanged(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getRecipientUserId()).isEqualTo(candidateUserId);
        assertThat(saved.getChannel()).isEqualTo(NotificationChannel.EMAIL);
        assertThat(saved.getEventType()).isEqualTo("APPLICATION_STATUS_CHANGED");
        assertThat(saved.getSourceEventId()).isEqualTo(applicationId);
        assertThat(saved.getRecipientAddress()).contains(candidateUserId.toString());
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(saved.getProviderMessageId()).isEqualTo("ses-message-id-123");
        assertThat(saved.getErrorMessage()).isNull();
        assertThat(saved.getSentAt()).isNotNull();

        verify(notificationSender).sendEmail(anyString(), anyString(), any());
    }

    @Test
    void onApplicationStatusChanged_writesAFailedLogRowWithErrorMessageWhenSendFails() {
        ApplicationStatusChangedEvent event = new ApplicationStatusChangedEvent(
                applicationId, requisitionId, candidateUserId, "SHORTLISTED", "REJECTED", Instant.now());

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(false, null, "SMTP connect refused"));

        consumer.onApplicationStatusChanged(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(saved.getProviderMessageId()).isNull();
        assertThat(saved.getErrorMessage()).isEqualTo("SMTP connect refused");
    }

    @Test
    void onApplicationStatusChanged_stillWritesAFailedLogRowWhenSenderThrows() {
        ApplicationStatusChangedEvent event = new ApplicationStatusChangedEvent(
                applicationId, requisitionId, candidateUserId, "SHORTLISTED", "OFFERED", Instant.now());

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenThrow(new RuntimeException("unexpected boom"));

        // Must never throw out of the listener method itself.
        consumer.onApplicationStatusChanged(event);

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(saved.getErrorMessage()).isEqualTo("unexpected boom");
    }
}
