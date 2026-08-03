package com.gurukul.search.matching;

import com.gurukul.common.event.ApplicationSubmitted;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.common.exception.ServiceUnavailableException;
import com.gurukul.search.matching.client.HiringServiceClient;
import com.gurukul.search.matching.client.TalentServiceClient;
import com.gurukul.search.matching.client.TalentServiceClient.MatchingProfileSummary;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Reacts to {@code hiring.application-submitted}: fetches the candidate's
 * matching profile from talent-service, computes a hybrid rule+embedding
 * match score via {@link MatchScoreCalculator}, then pushes it back to
 * hiring-service synchronously via {@link HiringServiceClient}.
 *
 * <p>Deliberately isolated in its own {@code com.gurukul.search.matching}
 * package — mirrors how {@code NotificationLogConsumer} was kept in its own
 * {@code hiring.notification} sub-package in hiring-service, specifically so
 * this is a clean future extraction point if OpenAI call volume or CPU load
 * for scoring ever becomes a scaling concern independent of search traffic.
 *
 * <p>A downstream service being unreachable ({@link ServiceUnavailableException})
 * is logged at ERROR with enough context to debug and then swallowed — same
 * idiom as other Kafka listeners in this codebase — rather than rethrown,
 * since rethrowing here would crash this consumer thread and, depending on
 * the container's error-handling config, could trigger an endless
 * redelivery-retry storm against a dependency that's already down.
 */
@Component
@RequiredArgsConstructor
public class ApplicationSubmittedConsumer {

    private static final Logger log = LoggerFactory.getLogger(ApplicationSubmittedConsumer.class);

    private final TalentServiceClient talentServiceClient;
    private final HiringServiceClient hiringServiceClient;
    private final MatchScoreCalculator matchScoreCalculator;

    @KafkaListener(topics = KafkaTopics.APPLICATION_SUBMITTED, groupId = "search-indexer")
    public void onApplicationSubmitted(ApplicationSubmitted event) {
        try {
            MatchingProfileSummary profile = talentServiceClient.getMatchingProfile(event.candidateProfileId());
            BigDecimal matchScore = matchScoreCalculator.calculate(event, profile);
            hiringServiceClient.updateMatchScore(event.applicationId(), matchScore);
            log.info("Computed match score {} for application {}", matchScore, event.applicationId());
        } catch (ServiceUnavailableException e) {
            log.error(
                    "Resume-matching pipeline could not complete for application {} (candidate profile {}, "
                            + "requisition {}) — a downstream service was unreachable: {}",
                    event.applicationId(), event.candidateProfileId(), event.requisitionId(), e.getMessage(), e);
        }
    }
}
