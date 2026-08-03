package com.gurukul.search.matching.client;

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
import java.util.List;
import java.util.UUID;

/**
 * Same 2s connect / 3s read timeout discipline as hiring-service's internal
 * clients ({@code TalentServiceClientImpl}, {@code CoreServiceClientImpl}) —
 * this call happens inside the {@code ApplicationSubmitted} Kafka listener,
 * not a user-facing request, but a hung talent-service should still fail
 * fast rather than block the consumer thread indefinitely.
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
    public MatchingProfileSummary getMatchingProfile(UUID candidateProfileId) {
        try {
            ApiEnvelope<TalentMatchingProfileResponse> envelope = restClient.get()
                    .uri("/internal/candidate-profiles/{id}/matching-profile", candidateProfileId)
                    .header(INTERNAL_API_KEY_HEADER, internalApiKey)
                    .retrieve()
                    .body(new ParameterizedTypeReference<ApiEnvelope<TalentMatchingProfileResponse>>() {
                    });
            TalentMatchingProfileResponse response = envelope.data();
            return new MatchingProfileSummary(
                    response.candidateProfileId(), response.educationRecords(), response.credentials(), response.resumeText());
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "talent-service is unavailable while fetching matching profile for candidate profile "
                            + candidateProfileId, e);
        }
    }

    /** Mirrors talent-service's own {@code ApiResponse<T>} envelope (gurukul-common). */
    private record ApiEnvelope<T>(boolean success, T data, String message, Instant timestamp) {
    }

    /** Trimmed mirror of talent-service's {@code MatchingProfileResponse}. */
    private record TalentMatchingProfileResponse(
            UUID candidateProfileId,
            List<EducationRecordSummary> educationRecords,
            List<CredentialSummary> credentials,
            String resumeText) {
    }
}
