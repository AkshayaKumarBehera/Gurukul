package com.gurukul.api.talent.dto;

import com.gurukul.api.talent.entity.CandidateProfile;
import com.gurukul.api.talent.entity.Credential;
import com.gurukul.api.talent.entity.EducationRecord;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProfileResponse(
        UUID id,
        String fullName,
        String email,
        String headline,
        String summary,
        String currentLocation,
        Integer noticePeriodDays,
        BigDecimal expectedSalaryMin,
        BigDecimal expectedSalaryMax,
        String profileVisibility,
        List<EducationItem> education,
        List<CredentialItem> credentials) {

    public record EducationItem(
            UUID id, String degree, String fieldOfStudy, String institutionName,
            Short startYear, Short endYear, String grade, boolean isHighest) {
        public static EducationItem from(EducationRecord e) {
            return new EducationItem(e.getId(), e.getDegree(), e.getFieldOfStudy(), e.getInstitutionName(),
                    e.getStartYear(), e.getEndYear(), e.getGrade(), e.isHighest());
        }
    }

    public record CredentialItem(
            UUID id, String credentialType, String issuingBody, LocalDate issuedOn,
            LocalDate expiresOn, String verificationStatus) {
        public static CredentialItem from(Credential c) {
            return new CredentialItem(c.getId(), c.getCredentialType(), c.getIssuingBody(),
                    c.getIssuedOn(), c.getExpiresOn(), c.getVerificationStatus().name());
        }
    }

    public static ProfileResponse from(CandidateProfile p, List<EducationRecord> education, List<Credential> credentials) {
        return new ProfileResponse(
                p.getId(),
                p.getFullName(),
                p.getEmail(),
                p.getHeadline(),
                p.getSummary(),
                p.getCurrentLocation(),
                p.getNoticePeriodDays(),
                p.getExpectedSalaryMin(),
                p.getExpectedSalaryMax(),
                p.getProfileVisibility().name(),
                education.stream().map(EducationItem::from).toList(),
                credentials.stream().map(CredentialItem::from).toList());
    }
}
