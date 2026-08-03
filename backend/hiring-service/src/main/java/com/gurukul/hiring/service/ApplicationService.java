package com.gurukul.hiring.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.ApplicationResponse;
import com.gurukul.hiring.dto.ApplicationStatusUpdateRequest;
import com.gurukul.hiring.dto.ApplyRequest;
import com.gurukul.hiring.dto.BulkApplicationStatusUpdateRequest;
import com.gurukul.hiring.dto.BulkStatusUpdateResponse;
import com.gurukul.hiring.entity.Application;
import com.gurukul.hiring.entity.ApplicationStageHistory;
import com.gurukul.hiring.entity.ApplicationStatus;
import com.gurukul.hiring.entity.Requisition;
import com.gurukul.hiring.entity.RequisitionStatus;
import com.gurukul.common.event.ApplicationStatusChangedEvent;
import com.gurukul.common.event.ApplicationSubmitted;
import com.gurukul.hiring.repository.ApplicationRepository;
import com.gurukul.hiring.repository.ApplicationStageHistoryRepository;
import com.gurukul.hiring.service.client.TalentServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
    private final TalentServiceClient talentServiceClient;
    private final HiringEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> listMine(UserPrincipal candidate, Pageable pageable) {
        TalentServiceClient.CandidateProfileSummary profile = talentServiceClient.getOrCreateCandidateProfile(
                candidate.getId(), candidate.getFullName(), candidate.getEmail());
        return applicationRepository.findAllByCandidateProfileIdAndDeletedAtIsNull(profile.id(), pageable)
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

    public ApplicationResponse apply(UserPrincipal candidate, UUID requisitionId, ApplyRequest request) {
        Requisition requisition = requisitionService.findEntity(requisitionId);
        if (requisition.getStatus() != RequisitionStatus.PUBLISHED) {
            throw new BadRequestException("This requisition is not open for applications");
        }

        TalentServiceClient.CandidateProfileSummary profile = talentServiceClient.getOrCreateCandidateProfile(
                candidate.getId(), candidate.getFullName(), candidate.getEmail());

        boolean alreadyActive = applicationRepository
                .existsByRequisitionIdAndCandidateProfileIdAndStatusNotInAndDeletedAtIsNull(
                        requisitionId, profile.id(), NON_BLOCKING_STATUSES);
        if (alreadyActive) {
            throw new ConflictException("You already have an active application for this requisition");
        }

        Application application = Application.builder()
                .requisition(requisition)
                .candidateProfileId(profile.id())
                .candidateUserId(profile.userId())
                .candidateName(profile.fullName())
                .coverNote(request.coverNote())
                .build();
        application = applicationRepository.save(application);
        recordHistory(application.getId(), null, ApplicationStatus.APPLIED, candidate.getId(), null);

        eventPublisher.publishApplicationSubmitted(new ApplicationSubmitted(
                application.getId(),
                requisition.getId(),
                application.getCandidateProfileId(),
                application.getCandidateUserId(),
                requisition.getSubject(),
                requisition.getMinQualification(),
                requisition.getEligibilityBody() != null ? requisition.getEligibilityBody().name() : null,
                requisition.getJobTitle().getRoleCategory().name(),
                requisition.getDescription(),
                Instant.now()));

        return ApplicationResponse.from(application);
    }

    public ApplicationResponse updateStatus(UUID id, UserPrincipal caller, ApplicationStatusUpdateRequest request) {
        Application application = findEntity(id);
        assertManages(application.getRequisition(), caller);
        ApplicationStatus previous = application.getStatus();
        ApplicationStateMachine.validateTransition(previous, request.status());

        application.setStatus(request.status());
        applicationRepository.save(application);
        recordHistory(id, previous, request.status(), caller.getId(), request.note());

        eventPublisher.publishApplicationStatusChanged(new ApplicationStatusChangedEvent(
                application.getId(),
                application.getRequisition().getId(),
                application.getCandidateUserId(),
                previous.name(),
                request.status().name(),
                Instant.now()));

        return ApplicationResponse.from(application);
    }

    /**
     * Loops the same per-id validation as {@link #updateStatus} — one Kafka
     * publish and one notification per application, not batched, so a bulk
     * action on N applications means N events. Acceptable at MVP volumes;
     * flagged rather than hidden.
     */
    public BulkStatusUpdateResponse bulkUpdateStatus(UserPrincipal caller, BulkApplicationStatusUpdateRequest request) {
        List<UUID> succeeded = new ArrayList<>();
        Map<UUID, String> failed = new LinkedHashMap<>();

        for (UUID applicationId : request.applicationIds()) {
            try {
                updateStatus(applicationId, caller, new ApplicationStatusUpdateRequest(request.status(), request.note()));
                succeeded.add(applicationId);
            } catch (ResourceNotFoundException | BadRequestException | AccessDeniedException e) {
                failed.put(applicationId, e.getMessage());
            }
        }

        return new BulkStatusUpdateResponse(succeeded, failed);
    }

    /** Called only by search-service's resume-matching pipeline; see MatchScoreInternalController. */
    public void updateMatchScore(UUID id, BigDecimal matchScore) {
        Application application = findEntity(id);
        application.setMatchScore(matchScore);
        applicationRepository.save(application);
    }

    /** PLATFORM_OPS may act on any institution's applications; an institution admin only their own. */
    private void assertManages(Requisition requisition, UserPrincipal caller) {
        if (caller.hasRole("PLATFORM_OPS")) {
            return;
        }
        UUID requisitionInstitutionId = requisition.getInstitutionId();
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
