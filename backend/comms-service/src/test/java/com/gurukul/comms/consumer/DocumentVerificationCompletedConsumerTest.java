package com.gurukul.comms.consumer;

import com.gurukul.comms.entity.NotificationLog;
import com.gurukul.comms.entity.NotificationStatus;
import com.gurukul.comms.repository.NotificationLogRepository;
import com.gurukul.comms.sender.NotificationSender;
import com.gurukul.common.event.DocumentVerificationCompleted;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentVerificationCompletedConsumerTest {

    @Mock private NotificationSender notificationSender;
    @Mock private NotificationLogRepository notificationLogRepository;

    @InjectMocks
    private DocumentVerificationCompletedConsumer consumer;

    private UUID verificationRequestId;
    private UUID documentId;
    private UUID candidateProfileId;
    private UUID candidateUserId;

    @BeforeEach
    void setUp() {
        verificationRequestId = UUID.randomUUID();
        documentId = UUID.randomUUID();
        candidateProfileId = UUID.randomUUID();
        candidateUserId = UUID.randomUUID();
    }

    @Test
    void onDocumentVerificationCompleted_sendsAnApprovalEmailAndWritesASentLogRow() {
        DocumentVerificationCompleted event = new DocumentVerificationCompleted(
                verificationRequestId, documentId, candidateProfileId, candidateUserId,
                "CREDENTIAL", UUID.randomUUID(), "APPROVED",
                UUID.randomUUID(), Instant.now(), null);

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(true, "ses-msg-approved", null));

        consumer.onDocumentVerificationCompleted(event);

        verify(notificationSender).sendEmail(anyString(),
                ArgumentMatchers.contains("verified"), anyString());

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getRecipientUserId()).isEqualTo(candidateUserId);
        assertThat(saved.getEventType()).isEqualTo("DOCUMENT_VERIFICATION_COMPLETED");
        assertThat(saved.getSourceEventId()).isEqualTo(verificationRequestId);
        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.SENT);
        assertThat(saved.getProviderMessageId()).isEqualTo("ses-msg-approved");
    }

    @Test
    void onDocumentVerificationCompleted_includesRejectionReasonAndWritesAFailedLogRowWhenSendFails() {
        DocumentVerificationCompleted event = new DocumentVerificationCompleted(
                verificationRequestId, documentId, candidateProfileId, candidateUserId,
                "CREDENTIAL", UUID.randomUUID(), "REJECTED",
                UUID.randomUUID(), Instant.now(), "Certificate image illegible");

        when(notificationSender.sendEmail(anyString(), anyString(), anyString()))
                .thenReturn(new NotificationSender.SendResult(false, null, "mailbox full"));

        consumer.onDocumentVerificationCompleted(event);

        verify(notificationSender).sendEmail(anyString(), anyString(),
                ArgumentMatchers.contains("Certificate image illegible"));

        ArgumentCaptor<NotificationLog> captor = ArgumentCaptor.forClass(NotificationLog.class);
        verify(notificationLogRepository).save(captor.capture());
        NotificationLog saved = captor.getValue();

        assertThat(saved.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(saved.getErrorMessage()).isEqualTo("mailbox full");
        assertThat(saved.getSourceEventId()).isEqualTo(verificationRequestId);
    }
}
