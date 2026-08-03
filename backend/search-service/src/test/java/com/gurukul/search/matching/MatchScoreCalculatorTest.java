package com.gurukul.search.matching;

import com.gurukul.common.event.ApplicationSubmitted;
import com.gurukul.search.matching.client.TalentServiceClient.CredentialSummary;
import com.gurukul.search.matching.client.TalentServiceClient.EducationRecordSummary;
import com.gurukul.search.matching.client.TalentServiceClient.MatchingProfileSummary;
import com.gurukul.search.matching.embedding.EmbeddingClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchScoreCalculatorTest {

    @Mock
    private EmbeddingClient embeddingClient;

    private ApplicationSubmitted event(String minQualification, String eligibilityBody, String roleCategory, String subject) {
        return new ApplicationSubmitted(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                subject, minQualification, eligibilityBody, roleCategory, "Looking for a great teacher", Instant.now());
    }

    @Test
    void wellMatchedProfileScoresHigh_whenNoResumeTextFallsBackToUncappedRuleScore() {
        // no embeddingClient interaction expected: resumeText is null, so
        // MatchScoreCalculator must skip straight to rule-only, never calling embed()
        MatchScoreCalculator calculator = new MatchScoreCalculator(embeddingClient, 0.4, 0.6);

        ApplicationSubmitted event = event("Master's Degree in Physics", "State Teaching Board", "SCIENCE", "Physics");
        MatchingProfileSummary profile = new MatchingProfileSummary(
                UUID.randomUUID(),
                List.of(new EducationRecordSummary("Master's Degree", "Physics", "State University", 2015, 2017, "A", true)),
                List.of(new CredentialSummary("Teaching License", "State Teaching Board", "VERIFIED")),
                null);

        BigDecimal score = calculator.calculate(event, profile);

        // rule score = 40 (education) + 30 (credential, verified) + 30 (subject) = 100
        // no embedding available -> fallback is the raw rule score (100), NOT ruleWeight * 100 (40)
        assertThat(score).isEqualByComparingTo(BigDecimal.valueOf(100));
        verifyNoInteractions(embeddingClient);
    }

    @Test
    void mismatchedEmptyProfileScoresLow() {
        MatchScoreCalculator calculator = new MatchScoreCalculator(embeddingClient, 0.4, 0.6);

        ApplicationSubmitted event = event("PhD in Chemistry", "National Board", "SCIENCE", "Chemistry");
        MatchingProfileSummary profile = new MatchingProfileSummary(
                UUID.randomUUID(), List.of(), List.of(), null);

        BigDecimal score = calculator.calculate(event, profile);

        assertThat(score).isEqualByComparingTo(BigDecimal.ZERO);
        verifyNoInteractions(embeddingClient);
    }

    @Test
    void unverifiedCredentialScoresLowerThanVerifiedCredential() {
        MatchScoreCalculator calculator = new MatchScoreCalculator(embeddingClient, 0.4, 0.6);

        ApplicationSubmitted event = event(null, "State Teaching Board", null, null);
        MatchingProfileSummary profile = new MatchingProfileSummary(
                UUID.randomUUID(), List.of(),
                List.of(new CredentialSummary("Teaching License", "State Teaching Board", "PENDING")),
                null);

        BigDecimal score = calculator.calculate(event, profile);

        // credential matches but isn't VERIFIED -> base 15 points only, not the 30 bonus total
        assertThat(score).isEqualByComparingTo(BigDecimal.valueOf(15));
    }

    @Test
    void noEligibilityBodyOrRecordsDegradesGracefullyWithoutThrowing() {
        MatchScoreCalculator calculator = new MatchScoreCalculator(embeddingClient, 0.4, 0.6);

        ApplicationSubmitted event = event(null, null, null, null);
        MatchingProfileSummary profile = new MatchingProfileSummary(UUID.randomUUID(), null, null, null);

        BigDecimal score = calculator.calculate(event, profile);

        assertThat(score).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void hybridScoreBlendsRuleAndEmbeddingWhenBothAvailable() {
        MatchScoreCalculator calculator = new MatchScoreCalculator(embeddingClient, 0.4, 0.6);

        ApplicationSubmitted event = event("Master's Degree in Physics", "State Teaching Board", "SCIENCE", "Physics");
        MatchingProfileSummary profile = new MatchingProfileSummary(
                UUID.randomUUID(),
                List.of(new EducationRecordSummary("Master's Degree", "Physics", "State University", 2015, 2017, "A", true)),
                List.of(new CredentialSummary("Teaching License", "State Teaching Board", "VERIFIED")),
                "Experienced physics teacher with a master's degree.");

        // identical vectors -> cosine similarity 1.0 -> embedding score scaled to 100
        float[] vector = {1f, 0f, 0f};
        when(embeddingClient.embed(anyString())).thenReturn(Optional.of(vector));

        BigDecimal score = calculator.calculate(event, profile);

        // ruleScore = 100, embeddingScore = 100 -> hybrid = 0.4*100 + 0.6*100 = 100
        assertThat(score).isEqualByComparingTo(BigDecimal.valueOf(100));
    }

    @Test
    void cosineSimilarityOfKnownOrthogonalVectorsIsZero() {
        double similarity = MatchScoreCalculator.cosineSimilarity(new float[] {1f, 0f}, new float[] {0f, 1f});
        assertThat(similarity).isEqualTo(0.0);
    }

    @Test
    void cosineSimilarityOfKnownIdenticalVectorsIsOne() {
        double similarity = MatchScoreCalculator.cosineSimilarity(new float[] {3f, 4f}, new float[] {3f, 4f});
        assertThat(similarity).isEqualTo(1.0, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void cosineSimilarityHandCalculatedExample() {
        // a=(1,2,3), b=(4,5,6): dot=32, |a|=sqrt(14), |b|=sqrt(77)
        // cosine = 32 / (sqrt(14)*sqrt(77)) = 32 / sqrt(1078) ~= 0.9746318461970762
        double similarity = MatchScoreCalculator.cosineSimilarity(new float[] {1f, 2f, 3f}, new float[] {4f, 5f, 6f});
        assertThat(similarity).isEqualTo(0.9746318461970762, org.assertj.core.data.Offset.offset(1e-9));
    }
}
