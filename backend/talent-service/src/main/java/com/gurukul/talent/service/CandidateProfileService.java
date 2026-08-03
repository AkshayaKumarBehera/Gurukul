package com.gurukul.talent.service;

import com.gurukul.common.security.UserPrincipal;
import com.gurukul.talent.dto.CandidateProfileSummaryResponse;
import com.gurukul.talent.dto.CredentialRequest;
import com.gurukul.talent.dto.EducationRequest;
import com.gurukul.talent.dto.ProfileResponse;
import com.gurukul.talent.dto.ProfileUpdateRequest;
import com.gurukul.talent.entity.CandidateProfile;
import com.gurukul.talent.entity.Credential;
import com.gurukul.talent.entity.EducationRecord;
import com.gurukul.talent.repository.CandidateProfileRepository;
import com.gurukul.talent.repository.CredentialRepository;
import com.gurukul.talent.repository.EducationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// Class-level @Transactional is deliberately read-write (not readOnly): even
// the "get" methods below may need to lazily create a CandidateProfile on a
// user's first access, and self-invocation (getOrCreate calling save within
// the same instance) doesn't go through the Spring proxy, so a stricter
// readOnly transaction on the outer call would make an inner write fail
// against Postgres. Keeping the whole class read-write sidesteps that trap
// rather than relying on proxy re-entry.
@Service
@RequiredArgsConstructor
@Transactional
public class CandidateProfileService {

    private final CandidateProfileRepository candidateProfileRepository;
    private final EducationRecordRepository educationRecordRepository;
    private final CredentialRepository credentialRepository;

    public ProfileResponse getMyProfile(UserPrincipal principal) {
        CandidateProfile profile = getOrCreate(principal.getId(), principal.getFullName(), principal.getEmail());
        return ProfileResponse.from(
                profile,
                educationRecordRepository.findAllByCandidateId(profile.getId()),
                credentialRepository.findAllByCandidateId(profile.getId()));
    }

    /**
     * Same candidate-own-call path as {@link #getMyProfile}, but returns the
     * entity itself rather than a DTO — used by {@code DocumentService}, which
     * needs the real {@link CandidateProfile} to build a {@code Document}'s
     * {@code @ManyToOne} association and its id for the object-store file key.
     */
    public CandidateProfile getMyProfileEntity(UserPrincipal principal) {
        return getOrCreate(principal.getId(), principal.getFullName(), principal.getEmail());
    }

    @Transactional
    public ProfileResponse updateMyProfile(UserPrincipal principal, ProfileUpdateRequest request) {
        CandidateProfile profile = getOrCreate(principal.getId(), principal.getFullName(), principal.getEmail());
        if (request.headline() != null) profile.setHeadline(request.headline());
        if (request.summary() != null) profile.setSummary(request.summary());
        if (request.currentLocation() != null) profile.setCurrentLocation(request.currentLocation());
        if (request.noticePeriodDays() != null) profile.setNoticePeriodDays(request.noticePeriodDays());
        if (request.expectedSalaryMin() != null) profile.setExpectedSalaryMin(request.expectedSalaryMin());
        if (request.expectedSalaryMax() != null) profile.setExpectedSalaryMax(request.expectedSalaryMax());
        candidateProfileRepository.save(profile);
        return getMyProfile(principal);
    }

    @Transactional
    public ProfileResponse addEducation(UserPrincipal principal, EducationRequest request) {
        CandidateProfile profile = getOrCreate(principal.getId(), principal.getFullName(), principal.getEmail());
        educationRecordRepository.save(EducationRecord.builder()
                .candidate(profile)
                .degree(request.degree())
                .fieldOfStudy(request.fieldOfStudy())
                .institutionName(request.institutionName())
                .startYear(request.startYear())
                .endYear(request.endYear())
                .grade(request.grade())
                .isHighest(request.isHighest())
                .build());
        return getMyProfile(principal);
    }

    @Transactional
    public ProfileResponse addCredential(UserPrincipal principal, CredentialRequest request) {
        CandidateProfile profile = getOrCreate(principal.getId(), principal.getFullName(), principal.getEmail());
        credentialRepository.save(Credential.builder()
                .candidate(profile)
                .credentialType(request.credentialType())
                .issuingBody(request.issuingBody())
                .credentialNumber(request.credentialNumber())
                .issuedOn(request.issuedOn())
                .expiresOn(request.expiresOn())
                .build());
        return getMyProfile(principal);
    }

    /**
     * Used only by {@code CandidateProfileInternalController}, which hiring-service
     * calls during {@code apply()}. hiring-service already validated the candidate's
     * JWT itself and asserts {@code userId}/{@code fullName}/{@code email} explicitly
     * in the request body — talent-service can't independently verify those claims
     * came from a real token on this call, so the {@code InternalApiKeyFilter} (not
     * Spring Security authentication) is what gates this endpoint.
     */
    public CandidateProfileSummaryResponse getOrCreateForInternalCall(UUID userId, String fullName, String email) {
        CandidateProfile profile = getOrCreate(userId, fullName, email);
        return new CandidateProfileSummaryResponse(profile.getId(), profile.getUserId(), profile.getFullName());
    }

    private CandidateProfile getOrCreate(UUID userId, String fullName, String email) {
        return candidateProfileRepository.findByUserId(userId)
                .orElseGet(() -> candidateProfileRepository.save(CandidateProfile.builder()
                        .userId(userId).fullName(fullName).email(email).build()));
    }
}
