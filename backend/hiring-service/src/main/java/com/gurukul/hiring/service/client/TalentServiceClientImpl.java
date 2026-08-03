package com.gurukul.hiring.service.client;

import com.gurukul.common.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Same 2s connect / 3s read timeout discipline as {@link CoreServiceClientImpl}
 * — this call happens inside {@code ApplicationService.apply()}'s transaction,
 * so a hung talent-service would otherwise hold that transaction open
 * indefinitely.
 */
@Component
public class TalentServiceClientImpl implements TalentServiceClient {

    private static final String INTERNAL_API_KEY_HEADER = "X-Internal-Api-Key";

    private final RestClient restClient;
    private final String internalApiKey;

    public TalentServiceClientImpl(
            @Value("${gurukul.services.talent-service.base-url}") String baseUrl,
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
    public CandidateProfileSummary getOrCreateCandidateProfile(UUID userId, String fullName, String email) {
        try {
            ApiEnvelope<TalentCandidateProfileSummaryResponse> envelope = restClient.post()
                    .uri("/internal/candidate-profiles/get-or-create")
                    .header(INTERNAL_API_KEY_HEADER, internalApiKey)
                    .body(new GetOrCreateRequest(userId, fullName, email))
                    .retrieve()
                    .body(new ParameterizedTypeReference<ApiEnvelope<TalentCandidateProfileSummaryResponse>>() {
                    });
            TalentCandidateProfileSummaryResponse response = envelope.data();
            return new CandidateProfileSummary(response.id(), response.userId(), response.fullName());
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "talent-service is unavailable while getting-or-creating a candidate profile for user " + userId, e);
        }
    }

    /** Mirrors talent-service's request body {@code GetOrCreateCandidateProfileRequest}. */
    private record GetOrCreateRequest(UUID userId, String fullName, String email) {
    }

    /** Mirrors core-service-style {@code ApiResponse<T>} envelope (gurukul-common). */
    private record ApiEnvelope<T>(boolean success, T data, String message, Instant timestamp) {
    }

    /** Trimmed mirror of talent-service's {@code CandidateProfileSummaryResponse}. */
    private record TalentCandidateProfileSummaryResponse(UUID id, UUID userId, String fullName) {
    }
}
