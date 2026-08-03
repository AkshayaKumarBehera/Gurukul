package com.gurukul.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Published to {@code talent.document-uploaded} by talent-service when a
 * candidate uploads a document. Consumed by verification-service, which
 * creates a {@code VerificationRequest} for document types that need manual
 * review (skips RESUME/OTHER).
 */
public record DocumentUploaded(
        UUID documentId,
        UUID candidateProfileId,
        UUID candidateUserId,
        String documentType,
        String fileKey,
        Instant uploadedAt) {
}
