package com.gurukul.hiring.service.client;

import java.util.UUID;

/**
 * hiring-service's HTTP boundary onto core-service's public institution/campus
 * API. Replaces the monolith's direct {@code InstitutionService.findEntity()}
 * / {@code CampusRepository} calls now that institutions and campuses live in
 * core-service's own database — reachable only over the network, never by a
 * live JPA relationship.
 *
 * <p>{@link InstitutionSummary}/{@link CampusSummary} are deliberately local,
 * trimmed records — hiring-service has no compile-time dependency on
 * core-service's module, only on this HTTP contract, and only carries the
 * fields it actually denormalizes onto {@code Requisition}.
 */
public interface CoreServiceClient {

    /**
     * @throws com.gurukul.common.exception.ResourceNotFoundException if core-service answers 404
     * @throws com.gurukul.common.exception.ServiceUnavailableException if core-service can't be reached
     *         or answers with any other non-2xx status
     */
    InstitutionSummary getInstitution(UUID institutionId);

    /**
     * @throws com.gurukul.common.exception.ResourceNotFoundException if core-service answers 404
     * @throws com.gurukul.common.exception.ServiceUnavailableException if core-service can't be reached
     *         or answers with any other non-2xx status
     */
    CampusSummary getCampus(UUID campusId);

    record InstitutionSummary(UUID id, String displayName, String institutionType, String verificationStatus) {
    }

    record CampusSummary(UUID id, String city, String state) {
    }
}
