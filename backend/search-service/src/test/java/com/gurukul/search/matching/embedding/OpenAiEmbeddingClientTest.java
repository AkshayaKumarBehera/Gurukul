package com.gurukul.search.matching.embedding;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiEmbeddingClientTest {

    @Test
    void embedReturnsEmptyWithoutAnyNetworkCall_whenApiKeyIsBlank() {
        // Blank api-key (as if OPENAI_API_KEY is unset, same situation as every
        // other unconfigured third-party credential in this sandbox) must short
        // circuit before any RestClient call is attempted -- if this test tried
        // to actually reach api.openai.com it would hang/fail in this sandbox,
        // which is exactly the failure mode the client is required to avoid.
        OpenAiEmbeddingClient client = new OpenAiEmbeddingClient(
                "", "text-embedding-3-small", "https://api.openai.com");

        Optional<float[]> result = client.embed("some resume text");

        assertThat(result).isEmpty();
    }

    @Test
    void embedReturnsEmpty_whenApiKeyIsNull() {
        OpenAiEmbeddingClient client = new OpenAiEmbeddingClient(
                null, "text-embedding-3-small", "https://api.openai.com");

        assertThat(client.embed("some resume text")).isEmpty();
    }

    @Test
    void embedReturnsEmpty_whenTextIsBlank_evenIfApiKeyWerePresent() {
        // Still must not attempt a network call: guards against embedding an
        // empty string incurring cost/latency for no useful signal.
        OpenAiEmbeddingClient client = new OpenAiEmbeddingClient(
                "sk-test-not-a-real-key", "text-embedding-3-small", "https://api.openai.com");

        assertThat(client.embed("   ")).isEmpty();
    }
}
