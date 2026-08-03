package com.gurukul.verification.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

/**
 * A platform-wide (not institution-scoped) request for a human platform-ops
 * reviewer to verify one uploaded document. Created by
 * {@link com.gurukul.verification.event.DocumentUploadedConsumer} on
 * talent.document-uploaded for DEGREE_CERTIFICATE/ID_PROOF documents only —
 * RESUME/OTHER never need manual review and never get a row here.
 *
 * <p>{@code candidateProfileId}, {@code candidateUserId}, and
 * {@code documentId} are plain UUIDs with no FK — they reference rows in
 * talent-service's own database, which this service never queries directly
 * (candidateUserId is denormalized here specifically so notifying the
 * candidate later doesn't require a lookup back into talent-service).
 */
@Getter
@Setter
@Entity
@Table(name = "verification_requests", schema = "verification")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class VerificationRequest extends BaseEntity {

    @Column(name = "candidate_profile_id", nullable = false)
    private UUID candidateProfileId;

    @Column(name = "candidate_user_id", nullable = false)
    private UUID candidateUserId;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false)
    private DocumentType documentType;

    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", nullable = false)
    private SubjectType subjectType;

    /**
     * The EducationRecord.id/Credential.id this request evidences — left
     * null for this pass. DocumentUploaded doesn't carry it, so there's no
     * way to know it precisely from the event alone; wiring it would need
     * talent-service to add it to a future version of DocumentUploaded, or
     * a follow-up lookup. Not required for the approve/reject workflow to
     * function, so not blocking on it here.
     */
    @Column(name = "subject_id")
    private UUID subjectId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private VerificationStatus status = VerificationStatus.PENDING;

    @Column(name = "reviewed_by")
    private UUID reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "rejection_reason", columnDefinition = "text")
    private String rejectionReason;
}
