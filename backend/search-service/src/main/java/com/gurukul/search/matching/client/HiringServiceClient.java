package com.gurukul.search.matching.client;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Synchronous call to hiring-service's internal match-score endpoint. Called
 * once the hybrid rule+embedding score has been computed — a definite
 * success/failure signal is needed here (not a fire-and-forget event) so the
 * consumer can decide whether the update actually landed.
 */
public interface HiringServiceClient {

    void updateMatchScore(UUID applicationId, BigDecimal matchScore);
}
