package com.gurukul.api.talent.service;

import com.gurukul.api.common.exception.ResourceNotFoundException;
import com.gurukul.api.iam.entity.User;
import com.gurukul.api.iam.repository.UserRepository;
import com.gurukul.api.talent.dto.CredentialRequest;
import com.gurukul.api.talent.dto.EducationRequest;
import com.gurukul.api.talent.dto.ProfileResponse;
import com.gurukul.api.talent.dto.ProfileUpdateRequest;
import com.gurukul.api.talent.entity.CandidateProfile;
import com.gurukul.api.talent.entity.Credential;
import com.gurukul.api.talent.entity.EducationRecord;
import com.gurukul.api.talent.repository.CandidateProfileRepository;
import com.gurukul.api.talent.repository.CredentialRepository;
import com.gurukul.api.talent.repository.EducationRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

// Class-level @Transactional is deliberately read-write (not readOnly): even
// the "get" methods below may need to lazily create a CandidateProfile on a
// user's first access, and self-invocation (getOrCreate calling
// createProfile within the same instance) doesn't go through the Spring
// proxy, so a stricter readOnly transaction on the outer call would make an
// inner write fail against Postgres. Keeping the whole class read-write
// sidesteps that trap rather than relying on proxy re-entry.
@Service
@RequiredArgsConstructor
@Transactional
public class CandidateProfileService {

    private final CandidateProfileRepository candidateProfileRepository;
    private final EducationRecordRepository educationRecordRepository;
    private final CredentialRepository credentialRepository;
    private final UserRepository userRepository;

    public ProfileResponse getMyProfile(UUID userId) {
        CandidateProfile profile = getOrCreate(userId);
        return ProfileResponse.from(
                profile,
                educationRecordRepository.findAllByCandidateId(profile.getId()),
                credentialRepository.findAllByCandidateId(profile.getId()));
    }

    @Transactional
    public ProfileResponse updateMyProfile(UUID userId, ProfileUpdateRequest request) {
        CandidateProfile profile = getOrCreate(userId);
        if (request.headline() != null) profile.setHeadline(request.headline());
        if (request.summary() != null) profile.setSummary(request.summary());
        if (request.currentLocation() != null) profile.setCurrentLocation(request.currentLocation());
        if (request.noticePeriodDays() != null) profile.setNoticePeriodDays(request.noticePeriodDays());
        if (request.expectedSalaryMin() != null) profile.setExpectedSalaryMin(request.expectedSalaryMin());
        if (request.expectedSalaryMax() != null) profile.setExpectedSalaryMax(request.expectedSalaryMax());
        candidateProfileRepository.save(profile);
        return getMyProfile(userId);
    }

    @Transactional
    public ProfileResponse addEducation(UUID userId, EducationRequest request) {
        CandidateProfile profile = getOrCreate(userId);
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
        return getMyProfile(userId);
    }

    @Transactional
    public ProfileResponse addCredential(UUID userId, CredentialRequest request) {
        CandidateProfile profile = getOrCreate(userId);
        credentialRepository.save(Credential.builder()
                .candidate(profile)
                .credentialType(request.credentialType())
                .issuingBody(request.issuingBody())
                .credentialNumber(request.credentialNumber())
                .issuedOn(request.issuedOn())
                .expiresOn(request.expiresOn())
                .build());
        return getMyProfile(userId);
    }

    /** For the Hiring module: fetch the entity a Requisition/Application needs to relate to. */
    public CandidateProfile findEntityByUserId(UUID userId) {
        return candidateProfileRepository.findByUserId(userId)
                .orElseGet(() -> createProfile(userId));
    }

    private CandidateProfile getOrCreate(UUID userId) {
        return candidateProfileRepository.findByUserId(userId)
                .orElseGet(() -> createProfile(userId));
    }

    /**
     * The one remaining call from {@code talent} into {@code iam}'s data —
     * everywhere else in this class works off {@code userId} alone or
     * {@code CandidateProfile}'s own denormalized {@code fullName}/{@code email}.
     * Once identity-service is actually extracted, this becomes a call to
     * its user-lookup API instead of a local repository call; nothing else
     * in this class needs to change.
     */
    @Transactional
    protected CandidateProfile createProfile(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", userId));
        return candidateProfileRepository.save(CandidateProfile.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .build());
    }
}
