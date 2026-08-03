package com.gurukul.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code verification.document-verification-completed} by
 * verification-service on approve/reject. Consumed by talent-service (mirrors
 * onto {@code Credential.verificationStatus} only when
 * {@code subjectType == CREDENTIAL}, no-op otherwise — {@code subjectType}
 * values other than CREDENTIAL have no equivalent status field to write yet)
 * and by comms-service (notify the candidate).
 */
public record DocumentVerificationCompleted(
        UUID verificationRequestId,
        UUID documentId,
        UUID candidateProfileId,
        UUID candidateUserId,
        String subjectType,
        UUID subjectId,
        String status,
        UUID reviewedByUserId,
        Instant reviewedAt,
        String rejectionReason) {
}
