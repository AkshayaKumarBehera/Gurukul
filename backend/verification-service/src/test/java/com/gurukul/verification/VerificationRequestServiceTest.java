package com.gurukul.verification;

import com.gurukul.common.event.DocumentVerificationCompleted;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.verification.dto.VerificationRequestResponse;
import com.gurukul.verification.entity.DocumentType;
import com.gurukul.verification.entity.SubjectType;
import com.gurukul.verification.entity.VerificationRequest;
import com.gurukul.verification.entity.VerificationStatus;
import com.gurukul.verification.repository.VerificationRequestRepository;
import com.gurukul.verification.repository.VerificationRequestStatusHistoryRepository;
import com.gurukul.verification.service.VerificationEventPublisher;
import com.gurukul.verification.service.VerificationRequestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VerificationRequestServiceTest {

    @Mock private VerificationRequestRepository verificationRequestRepository;
    @Mock private VerificationRequestStatusHistoryRepository historyRepository;
    @Mock private VerificationEventPublisher eventPublisher;

    @InjectMocks
    private VerificationRequestService verificationRequestService;

    private UUID requestId;
    private UUID candidateProfileId;
    private UUID candidateUserId;
    private UUID documentId;
    private VerificationRequest request;

    private static UserPrincipal principal(String... roles) {
        Set<GrantedAuthority> authorities = new java.util.HashSet<>();
        for (String role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        return new UserPrincipal(UUID.randomUUID(), "ops@example.com", "Platform Ops", null, authorities);
    }

    @BeforeEach
    void setUp() {
        requestId = UUID.randomUUID();
        candidateProfileId = UUID.randomUUID();
        candidateUserId = UUID.randomUUID();
        documentId = UUID.randomUUID();

        request = VerificationRequest.builder()
                .id(requestId)
                .candidateProfileId(candidateProfileId)
                .candidateUserId(candidateUserId)
                .documentId(documentId)
                .documentType(DocumentType.DEGREE_CERTIFICATE)
                .subjectType(SubjectType.EDUCATION_RECORD)
                .status(VerificationStatus.PENDING)
                .build();
    }

    @Test
    void approve_succeedsFromPendingAndPublishesVerifiedEvent() {
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.of(request));
        when(verificationRequestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        VerificationRequestResponse response = verificationRequestService.approve(requestId, caller);

        assertThat(response.status()).isEqualTo(VerificationStatus.VERIFIED.name());
        assertThat(response.reviewedBy()).isEqualTo(caller.getId());
        assertThat(response.reviewedAt()).isNotNull();

        ArgumentCaptor<DocumentVerificationCompleted> eventCaptor = ArgumentCaptor.forClass(DocumentVerificationCompleted.class);
        verify(eventPublisher).publishDocumentVerificationCompleted(eventCaptor.capture());
        DocumentVerificationCompleted event = eventCaptor.getValue();
        assertThat(event.verificationRequestId()).isEqualTo(requestId);
        assertThat(event.documentId()).isEqualTo(documentId);
        assertThat(event.candidateProfileId()).isEqualTo(candidateProfileId);
        assertThat(event.candidateUserId()).isEqualTo(candidateUserId);
        assertThat(event.subjectType()).isEqualTo(SubjectType.EDUCATION_RECORD.name());
        assertThat(event.subjectId()).isNull();
        assertThat(event.status()).isEqualTo(VerificationStatus.VERIFIED.name());
        assertThat(event.reviewedByUserId()).isEqualTo(caller.getId());
        assertThat(event.reviewedAt()).isNotNull();
        assertThat(event.rejectionReason()).isNull();

        verify(historyRepository).save(argThat(h ->
                h.getVerificationRequestId().equals(requestId)
                        && h.getFromStatus() == VerificationStatus.PENDING
                        && h.getToStatus() == VerificationStatus.VERIFIED
                        && h.getChangedBy().equals(caller.getId())));
    }

    @Test
    void approve_succeedsFromInReview() {
        request.setStatus(VerificationStatus.IN_REVIEW);
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.of(request));
        when(verificationRequestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        VerificationRequestResponse response = verificationRequestService.approve(requestId, caller);

        assertThat(response.status()).isEqualTo(VerificationStatus.VERIFIED.name());
        verify(eventPublisher).publishDocumentVerificationCompleted(any());
    }

    @Test
    void reject_succeedsAndSetsRejectionReason() {
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.of(request));
        when(verificationRequestRepository.save(any(VerificationRequest.class))).thenAnswer(inv -> inv.getArgument(0));

        VerificationRequestResponse response = verificationRequestService.reject(requestId, caller, "Certificate looks forged");

        assertThat(response.status()).isEqualTo(VerificationStatus.REJECTED.name());
        assertThat(response.rejectionReason()).isEqualTo("Certificate looks forged");
        assertThat(response.reviewedBy()).isEqualTo(caller.getId());

        ArgumentCaptor<DocumentVerificationCompleted> eventCaptor = ArgumentCaptor.forClass(DocumentVerificationCompleted.class);
        verify(eventPublisher).publishDocumentVerificationCompleted(eventCaptor.capture());
        assertThat(eventCaptor.getValue().status()).isEqualTo(VerificationStatus.REJECTED.name());
        assertThat(eventCaptor.getValue().rejectionReason()).isEqualTo("Certificate looks forged");

        verify(historyRepository).save(argThat(h ->
                h.getToStatus() == VerificationStatus.REJECTED && "Certificate looks forged".equals(h.getNote())));
    }

    @Test
    void approve_rejectsAnAlreadyVerifiedRequest() {
        request.setStatus(VerificationStatus.VERIFIED);
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> verificationRequestService.approve(requestId, caller))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(eventPublisher);
        verify(verificationRequestRepository, never()).save(any());
    }

    @Test
    void reject_rejectsAnAlreadyRejectedRequest() {
        request.setStatus(VerificationStatus.REJECTED);
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.of(request));

        assertThatThrownBy(() -> verificationRequestService.reject(requestId, caller, "too late"))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(eventPublisher);
        verify(verificationRequestRepository, never()).save(any());
    }

    @Test
    void approve_throwsResourceNotFoundWhenRequestDoesNotExist() {
        UserPrincipal caller = principal("PLATFORM_OPS");
        when(verificationRequestRepository.findByIdAndDeletedAtIsNull(requestId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> verificationRequestService.approve(requestId, caller))
                .isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(eventPublisher);
    }
}
