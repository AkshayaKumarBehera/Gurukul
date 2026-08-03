package com.gurukul.api.hiring.service;

import com.gurukul.api.common.dto.PageResponse;
import com.gurukul.api.common.exception.BadRequestException;
import com.gurukul.api.common.exception.ResourceNotFoundException;
import com.gurukul.api.core.entity.Campus;
import com.gurukul.api.core.entity.Institution;
import com.gurukul.api.core.repository.CampusRepository;
import com.gurukul.api.core.service.InstitutionService;
import com.gurukul.api.hiring.dto.RequisitionRequest;
import com.gurukul.api.hiring.dto.RequisitionResponse;
import com.gurukul.api.hiring.entity.JobTitle;
import com.gurukul.api.hiring.entity.Requisition;
import com.gurukul.api.hiring.entity.RequisitionStatus;
import com.gurukul.api.hiring.entity.RequisitionStatusHistory;
import com.gurukul.api.hiring.entity.RoleCategory;
import com.gurukul.api.hiring.event.RequisitionPublishedEvent;
import com.gurukul.api.hiring.repository.JobTitleRepository;
import com.gurukul.api.hiring.repository.RequisitionRepository;
import com.gurukul.api.hiring.repository.RequisitionStatusHistoryRepository;
import com.gurukul.api.security.UserPrincipal;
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
    private final CampusRepository campusRepository;
    private final InstitutionService institutionService;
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

        Institution institution = institutionService.findEntity(institutionId);
        JobTitle jobTitle = jobTitleRepository.findById(request.jobTitleId())
                .orElseThrow(() -> ResourceNotFoundException.of("JobTitle", request.jobTitleId()));
        Campus campus = null;
        if (request.campusId() != null) {
            campus = campusRepository.findById(request.campusId())
                    .orElseThrow(() -> ResourceNotFoundException.of("Campus", request.campusId()));
        }

        Requisition requisition = Requisition.builder()
                .institution(institution)
                .campus(campus)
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
        assertInstitutionAccess(requisition.getInstitution().getId(), caller);

        // BR-04: a teaching-role requisition can't go live without verification enabled.
        if (requisition.getJobTitle().getRoleCategory() == RoleCategory.TEACHING && !requisition.isRequiresVerification()) {
            throw new BadRequestException(
                    "BR-04 violation: teaching requisitions cannot disable mandatory eligibility verification");
        }

        RequisitionStatus previous = requisition.getStatus();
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
                requisition.getInstitution().getId(),
                requisition.getInstitution().getDisplayName(),
                requisition.getCampus() != null ? requisition.getCampus().getCity() : null,
                requisition.getCampus() != null ? requisition.getCampus().getState() : null,
                requisition.getPublishedAt()));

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
