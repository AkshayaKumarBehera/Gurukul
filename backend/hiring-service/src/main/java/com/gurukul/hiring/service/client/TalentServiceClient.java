package com.gurukul.hiring.service.client;

import java.util.UUID;

/**
 * hiring-service's HTTP boundary onto talent-service's internal
 * get-or-create-candidate-profile endpoint. Replaces the monolith's direct
 * {@code CandidateProfileService.findEntityByUserId()} call now that
 * candidate profiles live in talent-service's own database.
 */
public interface TalentServiceClient {

    /**
     * @param userId   the candidate's own user id, from their validated JWT
     * @param fullName the candidate's full name, from their validated JWT — asserted to talent-service,
     *                 not independently re-verified there (see talent-service's own Javadoc on this endpoint)
     * @param email    the candidate's email, from their validated JWT
     * @throws com.gurukul.common.exception.ServiceUnavailableException if talent-service can't be reached
     *         or answers with any non-2xx status
     */
    CandidateProfileSummary getOrCreateCandidateProfile(UUID userId, String fullName, String email);

    /** {@code id} is the candidate profile's own primary key — what hiring-service stores as {@code candidateProfileId}. */
    record CandidateProfileSummary(UUID id, UUID userId, String fullName) {
    }
}
