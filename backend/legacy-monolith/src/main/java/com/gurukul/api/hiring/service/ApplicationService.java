package com.gurukul.api.hiring.service;

import com.gurukul.api.common.exception.BadRequestException;
import com.gurukul.api.common.exception.ConflictException;
import com.gurukul.api.common.exception.ResourceNotFoundException;
import com.gurukul.api.hiring.dto.ApplicationResponse;
import com.gurukul.api.hiring.dto.ApplicationStatusUpdateRequest;
import com.gurukul.api.hiring.dto.ApplyRequest;
import com.gurukul.api.hiring.entity.Application;
import com.gurukul.api.hiring.entity.ApplicationStageHistory;
import com.gurukul.api.hiring.entity.ApplicationStatus;
import com.gurukul.api.hiring.entity.Requisition;
import com.gurukul.api.hiring.entity.RequisitionStatus;
import com.gurukul.api.hiring.event.ApplicationStatusChangedEvent;
import com.gurukul.api.hiring.repository.ApplicationRepository;
import com.gurukul.api.hiring.repository.ApplicationStageHistoryRepository;
import com.gurukul.api.security.UserPrincipal;
import com.gurukul.api.talent.entity.CandidateProfile;
import com.gurukul.api.talent.service.CandidateProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationService {

    /** BR-02: these two statuses don't block re-application — everything else does. */
    private static final Set<ApplicationStatus> NON_BLOCKING_STATUSES = EnumSet.of(
            ApplicationStatus.REJECTED, ApplicationStatus.WITHDRAWN);

    private final ApplicationRepository applicationRepository;
    private final ApplicationStageHistoryRepository historyRepository;
    private final RequisitionService requisitionService;
    private final CandidateProfileService candidateProfileService;
    private final HiringEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> listMine(UUID userId, Pageable pageable) {
        CandidateProfile candidate = candidateProfileService.findEntityByUserId(userId);
        return applicationRepository.findAllByCandidateIdAndDeletedAtIsNull(candidate.getId(), pageable)
                .map(ApplicationResponse::from);
    }

    /** The Employer Dashboard / ATS pipeline view — every applicant to one requisition. */
    @Transactional(readOnly = true)
    public Page<ApplicationResponse> listByRequisition(UUID requisitionId, UserPrincipal caller, Pageable pageable) {
        Requisition requisition = requisitionService.findEntity(requisitionId);
        assertManages(requisition, caller);
        return applicationRepository.findAllByRequisitionIdAndDeletedAtIsNull(requisitionId, pageable)
                .map(ApplicationResponse::from);
    }

    @Transactional(readOnly = true)
    public ApplicationResponse get(UUID id) {
        return ApplicationResponse.from(findEntity(id));
    }

    public Application findEntity(UUID id) {
        return applicationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Application", id));
    }

    public ApplicationResponse apply(UUID candidateUserId, UUID requisitionId, ApplyRequest request) {
        Requisition requisition = requisitionService.findEntity(requisitionId);
        if (requisition.getStatus() != RequisitionStatus.PUBLISHED) {
            throw new BadRequestException("This requisition is not open for applications");
        }
        CandidateProfile candidate = candidateProfileService.findEntityByUserId(candidateUserId);

        boolean alreadyActive = applicationRepository
                .existsByRequisitionIdAndCandidateIdAndStatusNotInAndDeletedAtIsNull(
                        requisitionId, candidate.getId(), NON_BLOCKING_STATUSES);
        if (alreadyActive) {
            throw new ConflictException("You already have an active application for this requisition");
        }

        Application application = Application.builder()
                .requisition(requisition)
                .candidate(candidate)
                .coverNote(request.coverNote())
                .build();
        application = applicationRepository.save(application);
        recordHistory(application.getId(), null, ApplicationStatus.APPLIED, candidateUserId, null);

        return ApplicationResponse.from(application);
    }

    public ApplicationResponse updateStatus(UUID id, UserPrincipal caller, ApplicationStatusUpdateRequest request) {
        Application application = findEntity(id);
        assertManages(application.getRequisition(), caller);
        ApplicationStatus previous = application.getStatus();

        application.setStatus(request.status());
        applicationRepository.save(application);
        recordHistory(id, previous, request.status(), caller.getId(), request.note());

        eventPublisher.publishApplicationStatusChanged(new ApplicationStatusChangedEvent(
                application.getId(),
                application.getRequisition().getId(),
                application.getCandidate().getUserId(),
                previous.name(),
                request.status().name(),
                Instant.now()));

        return ApplicationResponse.from(application);
    }

    /** PLATFORM_OPS may act on any institution's applications; an institution admin only their own. */
    private void assertManages(Requisition requisition, UserPrincipal caller) {
        if (caller.hasRole("PLATFORM_OPS")) {
            return;
        }
        UUID requisitionInstitutionId = requisition.getInstitution().getId();
        if (caller.getInstitutionId() == null || !caller.getInstitutionId().equals(requisitionInstitutionId)) {
            throw new AccessDeniedException("You do not administer the institution behind this requisition");
        }
    }

    private void recordHistory(UUID applicationId, ApplicationStatus from, ApplicationStatus to, UUID actorUserId, String note) {
        historyRepository.save(ApplicationStageHistory.builder()
                .applicationId(applicationId)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorUserId)
                .note(note)
                .build());
    }
}
