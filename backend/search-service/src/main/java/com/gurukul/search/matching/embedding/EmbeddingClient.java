package com.gurukul.search.matching.embedding;

import java.util.Optional;

/**
 * Abstraction over whatever text-embedding provider computes a dense vector
 * for a piece of text. {@link Optional#empty()} means "no embedding score
 * available" — every caller must fall back to rule-score-only in that case
 * (see {@code MatchScoreCalculator}), not treat it as an error.
 */
public interface EmbeddingClient {

    Optional<float[]> embed(String text);
}
