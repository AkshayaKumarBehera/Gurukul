package com.gurukul.verification.service;

import com.gurukul.common.event.DocumentVerificationCompleted;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.verification.dto.VerificationRequestResponse;
import com.gurukul.verification.entity.VerificationRequest;
import com.gurukul.verification.entity.VerificationRequestStatusHistory;
import com.gurukul.verification.entity.VerificationStatus;
import com.gurukul.verification.repository.VerificationRequestRepository;
import com.gurukul.verification.repository.VerificationRequestStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

/**
 * The Admin Portal verification queue's backing service. Every method here
 * is reached only through {@code VerificationRequestController}, which is
 * PLATFORM_OPS-only end to end — see the class-level design note there:
 * document verification is a platform-wide trust concern, not an
 * institution-scoped one, so unlike hiring-service there is no
 * institution-scoping check anywhere in this service.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class VerificationRequestService {

    /** Only these two are open/actionable; VERIFIED/REJECTED are terminal. */
    private static final Set<VerificationStatus> ACTIONABLE_STATUSES = EnumSet.of(
            VerificationStatus.PENDING, VerificationStatus.IN_REVIEW);

    private final VerificationRequestRepository verificationRequestRepository;
    private final VerificationRequestStatusHistoryRepository historyRepository;
    private final VerificationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<VerificationRequestResponse> list(VerificationStatus statusFilter, Pageable pageable) {
        Page<VerificationRequest> page = statusFilter == null
                ? verificationRequestRepository.findAllByDeletedAtIsNull(pageable)
                : verificationRequestRepository.findAllByStatusAndDeletedAtIsNull(statusFilter, pageable);
        return page.map(VerificationRequestResponse::from);
    }

    @Transactional(readOnly = true)
    public VerificationRequestResponse get(UUID id) {
        return VerificationRequestResponse.from(findEntity(id));
    }

    public VerificationRequestResponse approve(UUID id, UserPrincipal caller) {
        VerificationRequest request = findEntity(id);
        assertActionable(request);

        VerificationStatus previous = request.getStatus();
        request.setStatus(VerificationStatus.VERIFIED);
        request.setReviewedBy(caller.getId());
        request.setReviewedAt(Instant.now());
        verificationRequestRepository.save(request);

        recordHistory(request.getId(), previous, VerificationStatus.VERIFIED, caller.getId(), null);
        publishCompleted(request);

        return VerificationRequestResponse.from(request);
    }

    public VerificationRequestResponse reject(UUID id, UserPrincipal caller, String rejectionReason) {
        VerificationRequest request = findEntity(id);
        assertActionable(request);

        VerificationStatus previous = request.getStatus();
        request.setStatus(VerificationStatus.REJECTED);
        request.setReviewedBy(caller.getId());
        request.setReviewedAt(Instant.now());
        request.setRejectionReason(rejectionReason);
        verificationRequestRepository.save(request);

        recordHistory(request.getId(), previous, VerificationStatus.REJECTED, caller.getId(), rejectionReason);
        publishCompleted(request);

        return VerificationRequestResponse.from(request);
    }

    private VerificationRequest findEntity(UUID id) {
        return verificationRequestRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("VerificationRequest", id));
    }

    private void assertActionable(VerificationRequest request) {
        if (!ACTIONABLE_STATUSES.contains(request.getStatus())) {
            throw new BadRequestException(
                    "Verification request %s is already %s and cannot be reviewed again"
                            .formatted(request.getId(), request.getStatus()));
        }
    }

    private void recordHistory(UUID requestId, VerificationStatus from, VerificationStatus to, UUID actorUserId, String note) {
        historyRepository.save(VerificationRequestStatusHistory.builder()
                .verificationRequestId(requestId)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorUserId)
                .note(note)
                .build());
    }

    private void publishCompleted(VerificationRequest request) {
        eventPublisher.publishDocumentVerificationCompleted(new DocumentVerificationCompleted(
                request.getId(),
                request.getDocumentId(),
                request.getCandidateProfileId(),
                request.getCandidateUserId(),
                request.getSubjectType().name(),
                request.getSubjectId(),
                request.getStatus().name(),
                request.getReviewedBy(),
                request.getReviewedAt(),
                request.getRejectionReason()));
    }
}
