package com.gurukul.search.matching;

import com.gurukul.common.event.ApplicationSubmitted;
import com.gurukul.search.matching.client.TalentServiceClient.CredentialSummary;
import com.gurukul.search.matching.client.TalentServiceClient.EducationRecordSummary;
import com.gurukul.search.matching.client.TalentServiceClient.MatchingProfileSummary;
import com.gurukul.search.matching.embedding.EmbeddingClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Combines a rule-based score with an embedding-similarity score into one
 * hybrid 0-100 match score for a submitted application.
 *
 * <p>The rule-scoring buckets below are a first-pass heuristic, NOT sourced
 * from any spec (the PRD/Information-Architecture artifacts were unreachable
 * this session — same caveat as {@code RequisitionStateMachine}/
 * {@code ApplicationStateMachine} in hiring-service): simple case-insensitive
 * keyword matching, not a real academic-degree-hierarchy ontology or a
 * credentialing-body taxonomy.
 *
 * <p>{@code rule-weight} and {@code embedding-weight} are externally tunable
 * via {@code gurukul.matching.rule-weight} / {@code gurukul.matching.embedding-weight}
 * (defaults 0.4 / 0.6) so the blend can change without a redeploy.
 */
@Component
public class MatchScoreCalculator {

    private static final int EDUCATION_MATCH_POINTS = 40;
    private static final int CREDENTIAL_MATCH_BASE_POINTS = 15;
    private static final int CREDENTIAL_MATCH_VERIFIED_BONUS_POINTS = 15;
    private static final int SUBJECT_ALIGNMENT_POINTS = 30;
    private static final String VERIFIED_STATUS = "VERIFIED";

    private final EmbeddingClient embeddingClient;
    private final double ruleWeight;
    private final double embeddingWeight;

    public MatchScoreCalculator(
            EmbeddingClient embeddingClient,
            @Value("${gurukul.matching.rule-weight:0.4}") double ruleWeight,
            @Value("${gurukul.matching.embedding-weight:0.6}") double embeddingWeight) {
        this.embeddingClient = embeddingClient;
        this.ruleWeight = ruleWeight;
        this.embeddingWeight = embeddingWeight;
    }

    /**
     * @return a 0-100 hybrid match score, clamped to that range regardless of
     * configured weights.
     */
    public BigDecimal calculate(ApplicationSubmitted event, MatchingProfileSummary profile) {
        int ruleScore = ruleScore(event, profile);
        Optional<Double> embeddingScore = embeddingScore(event, profile);

        double hybrid = embeddingScore
                .map(score -> ruleWeight * ruleScore + embeddingWeight * score)
                // Fallback: when no embedding score is available (no OpenAI API
                // key configured, or the candidate has no resume text yet), use
                // the rule score directly rather than ruleWeight * ruleScore —
                // otherwise a rule-only score would be artificially capped at
                // ruleWeight * 100 (e.g. 40 out of 100 with the default weight),
                // which misrepresents a candidate for whom embedding scoring is
                // simply unavailable, not one who actually scored low.
                .orElse((double) ruleScore);

        long rounded = Math.round(hybrid);
        rounded = Math.max(0, Math.min(100, rounded));
        return BigDecimal.valueOf(rounded);
    }

    private int ruleScore(ApplicationSubmitted event, MatchingProfileSummary profile) {
        int educationScore = scoreEducationMatch(event.minQualification(), profile.educationRecords());
        int credentialScore = scoreCredentialMatch(event.eligibilityBody(), profile.credentials());
        int subjectScore = scoreSubjectAlignment(event.subject(), event.roleCategory(), profile.educationRecords());
        return educationScore + credentialScore + subjectScore;
    }

    private int scoreEducationMatch(String minQualification, List<EducationRecordSummary> educationRecords) {
        if (!StringUtils.hasText(minQualification) || isEmpty(educationRecords)) {
            return 0;
        }
        Set<String> qualificationKeywords = keywordsOf(minQualification);
        boolean anyMatch = educationRecords.stream()
                .anyMatch(record -> matchesAnyKeyword(record.degree(), qualificationKeywords));
        return anyMatch ? EDUCATION_MATCH_POINTS : 0;
    }

    private int scoreCredentialMatch(String eligibilityBody, List<CredentialSummary> credentials) {
        if (!StringUtils.hasText(eligibilityBody) || isEmpty(credentials)) {
            return 0;
        }
        Set<String> eligibilityKeywords = keywordsOf(eligibilityBody);
        for (CredentialSummary credential : credentials) {
            boolean typeMatches = matchesAnyKeyword(credential.credentialType(), eligibilityKeywords);
            boolean issuerMatches = matchesAnyKeyword(credential.issuingBody(), eligibilityKeywords);
            if (typeMatches || issuerMatches) {
                boolean verified = VERIFIED_STATUS.equalsIgnoreCase(credential.verificationStatus());
                return verified
                        ? CREDENTIAL_MATCH_BASE_POINTS + CREDENTIAL_MATCH_VERIFIED_BONUS_POINTS
                        : CREDENTIAL_MATCH_BASE_POINTS;
            }
        }
        return 0;
    }

    private int scoreSubjectAlignment(String subject, String roleCategory, List<EducationRecordSummary> educationRecords) {
        if (isEmpty(educationRecords)) {
            return 0;
        }
        Set<String> targetKeywords = Stream.concat(keywordsOf(subject).stream(), keywordsOf(roleCategory).stream())
                .collect(Collectors.toSet());
        if (targetKeywords.isEmpty()) {
            return 0;
        }
        boolean anyMatch = educationRecords.stream()
                .anyMatch(record -> matchesAnyKeyword(record.fieldOfStudy(), targetKeywords));
        return anyMatch ? SUBJECT_ALIGNMENT_POINTS : 0;
    }

    /**
     * Embeds the requisition's own text (subject + minQualification +
     * description, skipping nulls) and the candidate's resume text, then
     * scales their cosine similarity from [-1,1] to [0,100]. Returns
     * {@link Optional#empty()} — "no embedding score available" — when the
     * candidate has no resume text yet, or when either embedding call comes
     * back empty (no API key configured, or the OpenAI call failed); both
     * cases fall back to rule-score-only in {@link #calculate}.
     */
    private Optional<Double> embeddingScore(ApplicationSubmitted event, MatchingProfileSummary profile) {
        if (!StringUtils.hasText(profile.resumeText())) {
            return Optional.empty();
        }
        String requisitionText = Stream.of(event.subject(), event.minQualification(), event.description())
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" "));
        if (!StringUtils.hasText(requisitionText)) {
            return Optional.empty();
        }
        Optional<float[]> requisitionEmbedding = embeddingClient.embed(requisitionText);
        if (requisitionEmbedding.isEmpty()) {
            return Optional.empty();
        }
        Optional<float[]> resumeEmbedding = embeddingClient.embed(profile.resumeText());
        if (resumeEmbedding.isEmpty()) {
            return Optional.empty();
        }
        double cosine = cosineSimilarity(requisitionEmbedding.get(), resumeEmbedding.get());
        return Optional.of((cosine + 1) / 2 * 100);
    }

    /** Dot product / (magnitude1 * magnitude2) — plain cosine similarity, no library needed. */
    static double cosineSimilarity(float[] a, float[] b) {
        if (a.length != b.length) {
            throw new IllegalArgumentException("Embedding dimension mismatch: " + a.length + " vs " + b.length);
        }
        double dot = 0;
        double magnitudeA = 0;
        double magnitudeB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            magnitudeA += a[i] * a[i];
            magnitudeB += b[i] * b[i];
        }
        if (magnitudeA == 0 || magnitudeB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(magnitudeA) * Math.sqrt(magnitudeB));
    }

    private static boolean matchesAnyKeyword(String text, Set<String> keywords) {
        if (!StringUtils.hasText(text) || keywords.isEmpty()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        return keywords.stream().anyMatch(lower::contains);
    }

    private static Set<String> keywordsOf(String text) {
        if (!StringUtils.hasText(text)) {
            return Set.of();
        }
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(word -> word.length() >= 3)
                .collect(Collectors.toSet());
    }

    private static boolean isEmpty(List<?> list) {
        return list == null || list.isEmpty();
    }
}
