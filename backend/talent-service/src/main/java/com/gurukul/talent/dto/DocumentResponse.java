package com.gurukul.talent.dto;

import com.gurukul.talent.entity.Document;

import java.time.Instant;
import java.util.UUID;

/** {@code fileKey} is deliberately not exposed here — it's an internal storage detail. */
public record DocumentResponse(
        UUID id,
        String documentType,
        String originalFilename,
        long sizeBytes,
        String extractionStatus,
        Instant createdAt) {

    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getDocumentType().name(),
                document.getOriginalFilename(),
                document.getSizeBytes(),
                document.getExtractionStatus().name(),
                document.getCreatedAt());
    }
}
