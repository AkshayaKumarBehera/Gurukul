package com.gurukul.search.matching.embedding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.http.client.ClientHttpRequestFactoryBuilder;
import org.springframework.boot.http.client.ClientHttpRequestFactorySettings;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Hand-rolled thin {@code RestClient} wrapper over OpenAI's embeddings REST
 * endpoint, matching this codebase's established pattern for external HTTP
 * integrations ({@code CoreServiceClientImpl}, {@code TalentServiceClientImpl})
 * rather than pulling in a heavyweight third-party SDK.
 *
 * <p>2s connect / 5s read timeout — more generous than the 2s/3s convention
 * used for internal Docker-network hops, since this crosses the public
 * internet to a third-party API.
 *
 * <p>CRITICAL: there is no real OpenAI API key configured in this sandbox
 * environment (same situation as AWS/Razorpay elsewhere in this project).
 * When {@code OPENAI_API_KEY} is unset/blank, this client fails gracefully —
 * {@link #embed(String)} returns {@link Optional#empty()} immediately with
 * no network call at all, rather than crashing the matching pipeline. Every
 * caller must treat that as "no embedding score available" and fall back to
 * rule-score-only.
 */
@Component
public class OpenAiEmbeddingClient implements EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(OpenAiEmbeddingClient.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String model;
    private final AtomicBoolean warnedOnce = new AtomicBoolean(false);

    public OpenAiEmbeddingClient(
            @Value("${gurukul.matching.openai.api-key:}") String apiKey,
            @Value("${gurukul.matching.openai.embedding-model:text-embedding-3-small}") String model,
            @Value("${gurukul.matching.openai.base-url:https://api.openai.com}") String baseUrl) {
        this.apiKey = apiKey;
        this.model = model;
        ClientHttpRequestFactorySettings settings = ClientHttpRequestFactorySettings.defaults()
                .withConnectTimeout(Duration.ofSeconds(2))
                .withReadTimeout(Duration.ofSeconds(5));
        ClientHttpRequestFactory requestFactory = ClientHttpRequestFactoryBuilder.detect().build(settings);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public Optional<float[]> embed(String text) {
        if (!StringUtils.hasText(apiKey)) {
            if (warnedOnce.compareAndSet(false, true)) {
                log.warn("OPENAI_API_KEY is not configured — embedding scoring is disabled for this instance; "
                        + "matching falls back to rule-score-only for every application. This warning is logged once.");
            }
            return Optional.empty();
        }
        if (!StringUtils.hasText(text)) {
            return Optional.empty();
        }
        try {
            EmbeddingResponse response = restClient.post()
                    .uri("/v1/embeddings")
                    .header("Authorization", "Bearer " + apiKey)
                    .body(new EmbeddingRequest(model, text))
                    .retrieve()
                    .body(EmbeddingResponse.class);
            if (response == null || response.data() == null || response.data().isEmpty()) {
                log.error("OpenAI embeddings response had no data for input of length {}", text.length());
                return Optional.empty();
            }
            return Optional.of(response.data().get(0).embedding());
        } catch (RestClientException e) {
            log.error("OpenAI embeddings call failed — falling back to rule-score-only for this match", e);
            return Optional.empty();
        }
    }

    private record EmbeddingRequest(String model, String input) {
    }

    private record EmbeddingResponse(List<EmbeddingDatum> data) {
    }

    private record EmbeddingDatum(float[] embedding, int index) {
    }
}
