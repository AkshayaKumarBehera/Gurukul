package com.gurukul.api.hiring.dto;

import com.gurukul.api.hiring.entity.Requisition;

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
        Instant publishedAt) {

    public static RequisitionResponse from(Requisition r) {
        return new RequisitionResponse(
                r.getId(),
                r.getInstitution().getId(),
                r.getInstitution().getDisplayName(),
                r.getInstitution().getInstitutionType().name(),
                r.getInstitution().getVerificationStatus().name(),
                r.getCampus() != null ? r.getCampus().getCity() : null,
                r.getCampus() != null ? r.getCampus().getState() : null,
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
                r.getPublishedAt());
    }
}
