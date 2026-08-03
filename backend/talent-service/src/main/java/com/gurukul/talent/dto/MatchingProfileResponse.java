package com.gurukul.talent.dto;

import java.util.List;
import java.util.UUID;

/**
 * FROZEN CONTRACT — search-service's resume-matching pipeline is coded
 * against this exact shape. Do not rename/retype/reorder fields here without
 * coordinating with that team.
 */
public record MatchingProfileResponse(
        UUID candidateProfileId,
        List<EducationRecordSummary> educationRecords,
        List<CredentialSummary> credentials,
        String resumeText) {

    public record EducationRecordSummary(
            String degree,
            String fieldOfStudy,
            String institutionName,
            Integer startYear,
            Integer endYear,
            String grade,
            boolean isHighest) {
    }

    public record CredentialSummary(
            String credentialType,
            String issuingBody,
            String verificationStatus) {
    }
}
