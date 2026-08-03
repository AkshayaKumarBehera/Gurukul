package com.gurukul.search.matching.client;

import com.gurukul.common.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.UUID;

/**
 * Same 2s connect / 3s read timeout discipline as every other internal
 * client in this codebase (hiring-service's {@code TalentServiceClientImpl},
 * {@code CoreServiceClientImpl}).
 */
@Component
public class HiringServiceClientImpl implements HiringServiceClient {

    private static final String INTERNAL_API_KEY_HEADER = "X-Internal-Api-Key";

    private final RestClient restClient;
    private final String internalApiKey;

    public HiringServiceClientImpl(
            @Value("${gurukul.services.hiring-service.base-url}") String baseUrl,
            @Value("${gurukul.internal-api-key}") String internalApiKey) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(3));
        ClientHttpRequestFactory requestFactory = ClientHttpRequestFactoryBuilder.detect().build(settings);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.internalApiKey = internalApiKey;
    }

    @Override
    public void updateMatchScore(UUID applicationId, BigDecimal matchScore) {
        try {
            restClient.patch()
                    .uri("/internal/applications/{id}/match-score", applicationId)
                    .header(INTERNAL_API_KEY_HEADER, internalApiKey)
                    .body(new MatchScoreUpdateRequest(matchScore))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "hiring-service is unavailable while updating match score for application " + applicationId, e);
        }
    }

    /** Mirrors hiring-service's own {@code MatchScoreUpdateRequest} request body. */
    private record MatchScoreUpdateRequest(BigDecimal matchScore) {
    }
}
