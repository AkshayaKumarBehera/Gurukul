package com.gurukul.hiring.service;

import com.gurukul.common.dto.PageResponse;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.AssignRecruiterRequest;
import com.gurukul.hiring.dto.RequisitionRequest;
import com.gurukul.hiring.dto.RequisitionResponse;
import com.gurukul.hiring.entity.JobTitle;
import com.gurukul.hiring.entity.Requisition;
import com.gurukul.hiring.entity.RequisitionStatus;
import com.gurukul.hiring.entity.RequisitionStatusHistory;
import com.gurukul.hiring.entity.RoleCategory;
import com.gurukul.common.event.RequisitionPublishedEvent;
import com.gurukul.hiring.repository.JobTitleRepository;
import com.gurukul.hiring.repository.RequisitionRepository;
import com.gurukul.hiring.repository.RequisitionStatusHistoryRepository;
import com.gurukul.hiring.service.client.CoreServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RequisitionService {

    private final RequisitionRepository requisitionRepository;
    private final RequisitionStatusHistoryRepository historyRepository;
    private final JobTitleRepository jobTitleRepository;
    private final CoreServiceClient coreServiceClient;
    private final HiringEventPublisher eventPublisher;

    /**
     * Cached as a plain {@link PageResponse} record, not Spring Data's
     * {@link Page} — {@code PageImpl} has no Jackson creator and isn't
     * meant for JSON round-tripping (Spring Data's own serializer warns
     * about this at runtime), so a cache write succeeds but every cache-hit
     * read throws. {@code PageResponse} is a plain record with a canonical
     * constructor Jackson can rebuild directly.
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "jobSearch", key = "'published:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PageResponse<RequisitionResponse> listPublished(Pageable pageable) {
        return PageResponse.from(requisitionRepository
                .findAllByStatusAndDeletedAtIsNull(RequisitionStatus.PUBLISHED, pageable)
                .map(RequisitionResponse::from));
    }

    /** Every status, not just PUBLISHED — the Employer Dashboard's own view of its requisitions. */
    @Transactional(readOnly = true)
    public Page<RequisitionResponse> listByInstitution(UUID institutionId, UserPrincipal caller, Pageable pageable) {
        assertInstitutionAccess(institutionId, caller);
        return requisitionRepository.findAllByInstitutionIdAndDeletedAtIsNull(institutionId, pageable)
                .map(RequisitionResponse::from);
    }

    @Transactional(readOnly = true)
    public RequisitionResponse get(UUID id) {
        return RequisitionResponse.from(findEntity(id));
    }

    public Requisition findEntity(UUID id) {
        return requisitionRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Requisition", id));
    }

    @CacheEvict(value = "jobSearch", allEntries = true)
    public RequisitionResponse create(UUID institutionId, UserPrincipal caller, RequisitionRequest request) {
        assertInstitutionAccess(institutionId, caller);

        JobTitle jobTitle = jobTitleRepository.findById(request.jobTitleId())
                .orElseThrow(() -> ResourceNotFoundException.of("JobTitle", request.jobTitleId()));

        // Resolve institution/campus data from core-service (and fail fast on a
        // bad id or an unreachable dependency) before building/saving anything
        // locally — never leave a half-written Requisition row behind because a
        // remote call failed partway through.
        CoreServiceClient.InstitutionSummary institution = coreServiceClient.getInstitution(institutionId);
        CoreServiceClient.CampusSummary campus = null;
        if (request.campusId() != null) {
            campus = coreServiceClient.getCampus(request.campusId());
        }

        Requisition requisition = Requisition.builder()
                .institutionId(institution.id())
                .institutionName(institution.displayName())
                .institutionType(institution.institutionType())
                .institutionVerificationStatus(institution.verificationStatus())
                .campusId(campus != null ? campus.id() : null)
                .campusCity(campus != null ? campus.city() : null)
                .campusState(campus != null ? campus.state() : null)
                .jobTitle(jobTitle)
                .engagementType(request.engagementType())
                .subject(request.subject())
                .eligibilityBody(request.eligibilityBody())
                .minQualification(request.minQualification())
                .description(request.description())
                .vacanciesCount(request.vacanciesCount())
                .createdByUserId(caller.getId())
                .build();
        requisition = requisitionRepository.save(requisition);
        recordHistory(requisition.getId(), null, RequisitionStatus.DRAFT, caller.getId());
        return RequisitionResponse.from(requisition);
    }

    @CacheEvict(value = "jobSearch", allEntries = true)
    public RequisitionResponse publish(UUID id, UserPrincipal caller) {
        Requisition requisition = findEntity(id);
        assertInstitutionAccess(requisition.getInstitutionId(), caller);

        RequisitionStatus previous = requisition.getStatus();
        RequisitionStateMachine.validateTransition(previous, RequisitionStatus.PUBLISHED);

        // BR-04: a teaching-role requisition can't go live without verification enabled.
        if (requisition.getJobTitle().getRoleCategory() == RoleCategory.TEACHING && !requisition.isRequiresVerification()) {
            throw new BadRequestException(
                    "BR-04 violation: teaching requisitions cannot disable mandatory eligibility verification");
        }

        requisition.setStatus(RequisitionStatus.PUBLISHED);
        requisition.setPublishedAt(Instant.now());
        requisitionRepository.save(requisition);
        recordHistory(id, previous, RequisitionStatus.PUBLISHED, caller.getId());

        eventPublisher.publishRequisitionPublished(new RequisitionPublishedEvent(
                requisition.getId(),
                requisition.getJobTitle().getName(),
                requisition.getSubject(),
                requisition.getEngagementType().name(),
                requisition.getJobTitle().getRoleCategory().name(),
                requisition.getInstitutionId(),
                requisition.getInstitutionName(),
                requisition.getCampusCity(),
                requisition.getCampusState(),
                requisition.getPublishedAt()));

        return RequisitionResponse.from(requisition);
    }

    /**
     * Every transition except -> PUBLISHED, which stays on {@link #publish}
     * so BR-04's check lives in exactly one place.
     */
    @CacheEvict(value = "jobSearch", allEntries = true)
    public RequisitionResponse updateStatus(UUID id, UserPrincipal caller, RequisitionStatus newStatus) {
        if (newStatus == RequisitionStatus.PUBLISHED) {
            throw new BadRequestException("Use POST /requisitions/{id}/publish to publish a requisition");
        }
        Requisition requisition = findEntity(id);
        assertInstitutionAccess(requisition.getInstitutionId(), caller);

        RequisitionStatus previous = requisition.getStatus();
        RequisitionStateMachine.validateTransition(previous, newStatus);

        requisition.setStatus(newStatus);
        if (newStatus == RequisitionStatus.CLOSED) {
            requisition.setClosedAt(Instant.now());
        }
        requisitionRepository.save(requisition);
        recordHistory(id, previous, newStatus, caller.getId());

        return RequisitionResponse.from(requisition);
    }

    public RequisitionResponse assignRecruiter(UUID id, UserPrincipal caller, AssignRecruiterRequest request) {
        Requisition requisition = findEntity(id);
        assertInstitutionAccess(requisition.getInstitutionId(), caller);

        requisition.setAssignedRecruiterId(request.recruiterId());
        requisitionRepository.save(requisition);

        return RequisitionResponse.from(requisition);
    }

    /** PLATFORM_OPS may act on any institution; everyone else only their own. */
    private void assertInstitutionAccess(UUID institutionId, UserPrincipal caller) {
        if (caller.hasRole("PLATFORM_OPS")) {
            return;
        }
        if (caller.getInstitutionId() == null || !caller.getInstitutionId().equals(institutionId)) {
            throw new AccessDeniedException("You do not administer this institution");
        }
    }

    private void recordHistory(UUID requisitionId, RequisitionStatus from, RequisitionStatus to, UUID actorUserId) {
        historyRepository.save(RequisitionStatusHistory.builder()
                .requisitionId(requisitionId)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorUserId)
                .build());
    }
}
