package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.Application;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        UUID requisitionId,
        String requisitionTitle,
        String institutionName,
        UUID candidateId,
        String candidateName,
        String status,
        BigDecimal matchScore,
        String coverNote,
        Instant appliedAt,
        Instant updatedAt) {

    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(
                a.getId(),
                a.getRequisition().getId(),
                a.getRequisition().getJobTitle().getName(),
                a.getRequisition().getInstitutionName(),
                a.getCandidateProfileId(),
                a.getCandidateName(),
                a.getStatus().name(),
                a.getMatchScore(),
                a.getCoverNote(),
                a.getCreatedAt(),
                a.getUpdatedAt());
    }
}
