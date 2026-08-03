package com.gurukul.hiring.service.client;

import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.exception.ServiceUnavailableException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Explicit 2s connect / 3s read timeouts — a hung dependency call inside a
 * request-scoped transaction (e.g. {@code RequisitionService.create()}) is
 * the single biggest new failure mode this service split introduces, so this
 * deliberately never relies on {@link RestClient}'s untimed defaults.
 */
@Component
public class CoreServiceClientImpl implements CoreServiceClient {

    private final RestClient restClient;

    public CoreServiceClientImpl(@Value("${gurukul.services.core-service.base-url}") String baseUrl) {
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(3));
        ClientHttpRequestFactory requestFactory = ClientHttpRequestFactoryBuilder.detect().build(settings);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public InstitutionSummary getInstitution(UUID institutionId) {
        CoreInstitutionResponse response = get(
                "/api/v1/institutions/{id}", institutionId, "Institution",
                new ParameterizedTypeReference<ApiEnvelope<CoreInstitutionResponse>>() {
                });
        return new InstitutionSummary(
                response.id(), response.displayName(), response.institutionType(), response.verificationStatus());
    }

    @Override
    public CampusSummary getCampus(UUID campusId) {
        CoreCampusResponse response = get(
                "/api/v1/campuses/{id}", campusId, "Campus",
                new ParameterizedTypeReference<ApiEnvelope<CoreCampusResponse>>() {
                });
        return new CampusSummary(response.id(), response.city(), response.state());
    }

    private <T> T get(String uriTemplate, UUID id, String resourceName, ParameterizedTypeReference<ApiEnvelope<T>> type) {
        try {
            ApiEnvelope<T> envelope = restClient.get()
                    .uri(uriTemplate, id)
                    .retrieve()
                    .body(type);
            return envelope.data();
        } catch (HttpClientErrorException.NotFound e) {
            throw ResourceNotFoundException.of(resourceName, id);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException(
                    "core-service is unavailable while fetching " + resourceName + " " + id, e);
        }
    }

    /** Mirrors core-service's own {@code ApiResponse<T>} envelope shape (gurukul-common). */
    private record ApiEnvelope<T>(boolean success, T data, String message, Instant timestamp) {
    }

    /** Trimmed mirror of core-service's {@code InstitutionResponse} — only the fields hiring-service denormalizes. */
    private record CoreInstitutionResponse(
            UUID id, String legalName, String displayName, String institutionType,
            String kycStatus, String verificationStatus, String websiteUrl) {
    }

    /** Trimmed mirror of core-service's {@code CampusResponse}. */
    private record CoreCampusResponse(
            UUID id, UUID institutionId, String name, String city, String state, String country, String timezone) {
    }
}
