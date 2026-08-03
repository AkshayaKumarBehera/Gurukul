package com.gurukul.search.matching.client;

import java.util.List;
import java.util.UUID;

/**
 * Synchronous call to talent-service's internal candidate-matching-profile
 * endpoint — the frozen contract this resume-matching pipeline is coded
 * against. See {@link TalentServiceClientImpl} for the {@code RestClient}
 * wiring, copied from hiring-service's own internal clients.
 */
public interface TalentServiceClient {

    MatchingProfileSummary getMatchingProfile(UUID candidateProfileId);

    /** Trimmed mirror of talent-service's {@code MatchingProfileResponse}. */
    record MatchingProfileSummary(
            UUID candidateProfileId,
            List<EducationRecordSummary> educationRecords,
            List<CredentialSummary> credentials,
            String resumeText) {
    }

    /** Trimmed mirror of talent-service's {@code EducationRecordSummary}. */
    record EducationRecordSummary(
            String degree, String fieldOfStudy, String institutionName,
            Integer startYear, Integer endYear, String grade, boolean isHighest) {
    }

    /** Trimmed mirror of talent-service's {@code CredentialSummary}. */
    record CredentialSummary(String credentialType, String issuingBody, String verificationStatus) {
    }
}
