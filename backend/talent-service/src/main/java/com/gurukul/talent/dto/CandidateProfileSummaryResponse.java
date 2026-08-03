package com.gurukul.talent.dto;

import java.util.UUID;

/** {@code id} is the candidate profile's own primary key — what hiring-service stores as its {@code candidateProfileId}. */
public record CandidateProfileSummaryResponse(UUID id, UUID userId, String fullName) {
}
