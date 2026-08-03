package com.gurukul.verification.dto;

import com.gurukul.verification.entity.VerificationRequest;

import java.time.Instant;
import java.util.UUID;

public record VerificationRequestResponse(
        UUID id,
        UUID candidateProfileId,
        UUID candidateUserId,
        UUID documentId,
        String documentType,
        String subjectType,
        UUID subjectId,
        String status,
        UUID reviewedBy,
        Instant reviewedAt,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {

    public static VerificationRequestResponse from(VerificationRequest r) {
        return new VerificationRequestResponse(
                r.getId(),
                r.getCandidateProfileId(),
                r.getCandidateUserId(),
                r.getDocumentId(),
                r.getDocumentType().name(),
                r.getSubjectType().name(),
                r.getSubjectId(),
                r.getStatus().name(),
                r.getReviewedBy(),
                r.getReviewedAt(),
                r.getRejectionReason(),
                r.getCreatedAt(),
                r.getUpdatedAt());
    }
}
