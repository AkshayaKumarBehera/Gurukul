package com.gurukul.talent.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;

/**
 * Mirrors {@code talent.documents} — an uploaded candidate document (resume,
 * degree certificate, ID proof, etc.), the object-store key it lives under,
 * and the outcome of best-effort text extraction over it. {@code uploadedAt}
 * is deliberately not a field here — {@link BaseEntity#getCreatedAt()} already
 * is that.
 */
@Getter
@Setter
@Entity
@Table(name = "documents", schema = "talent")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Document extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_type", nullable = false)
    private DocumentType documentType;

    /** The object-store key (bucket-relative path) — NOT the file bytes themselves. */
    @Column(name = "file_key", nullable = false)
    private String fileKey;

    @Column(name = "original_filename", nullable = false)
    private String originalFilename;

    @Column(name = "content_type", nullable = false)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_status", nullable = false)
    @lombok.Builder.Default
    private ExtractionStatus extractionStatus = ExtractionStatus.PENDING;

    @Column(name = "extracted_text", columnDefinition = "text")
    private String extractedText;

    @Column(name = "extracted_at")
    private Instant extractedAt;
}
