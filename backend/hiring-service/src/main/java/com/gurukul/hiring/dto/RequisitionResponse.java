package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.Requisition;

import java.time.Instant;
import java.util.UUID;

public record RequisitionResponse(
        UUID id,
        UUID institutionId,
        String institutionName,
        String institutionType,
        String institutionVerificationStatus,
        String campusCity,
        String campusState,
        String jobTitle,
        String roleCategory,
        String engagementType,
        String subject,
        String eligibilityBody,
        String minQualification,
        String description,
        int vacanciesCount,
        String status,
        boolean requiresVerification,
        UUID assignedRecruiterId,
        Instant publishedAt,
        Instant closedAt) {

    public static RequisitionResponse from(Requisition r) {
        return new RequisitionResponse(
                r.getId(),
                r.getInstitutionId(),
                r.getInstitutionName(),
                r.getInstitutionType(),
                r.getInstitutionVerificationStatus(),
                r.getCampusCity(),
                r.getCampusState(),
                r.getJobTitle().getName(),
                r.getJobTitle().getRoleCategory().name(),
                r.getEngagementType().name(),
                r.getSubject(),
                r.getEligibilityBody() != null ? r.getEligibilityBody().name() : null,
                r.getMinQualification(),
                r.getDescription(),
                r.getVacanciesCount(),
                r.getStatus().name(),
                r.isRequiresVerification(),
                r.getAssignedRecruiterId(),
                r.getPublishedAt(),
                r.getClosedAt());
    }
}
