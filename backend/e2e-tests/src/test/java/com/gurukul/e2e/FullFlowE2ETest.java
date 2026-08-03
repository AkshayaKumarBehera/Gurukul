package com.gurukul.e2e;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.time.Duration;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Ports the old monolith's Testcontainers-backed EndToEndFlowIT to the real
 * split: every call here goes through the gateway's single base URL
 * (http://localhost:8080/api/v1) — exactly what the frontend uses — and
 * actually crosses process/network/database boundaries between 5 separate
 * services, not one Spring context. Prerequisite: `docker compose up -d
 * --wait` from backend/ must already be running.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FullFlowE2ETest {

    private static final String BASE_URL = "http://localhost:8080/api/v1";
    private static final String stamp = String.valueOf(System.currentTimeMillis());

    private static String adminAccessToken;
    private static String adminRefreshToken;
    private static UUID institutionId;
    private static UUID jobTitleId;
    private static UUID requisitionId;

    private static String candidateAccessToken;
    private static String candidateRefreshToken;
    private static UUID applicationId;

    @BeforeAll
    static void setUp() {
        RestAssured.baseURI = BASE_URL;
    }

    @Order(1)
    @Test
    void step1_institutionAdminSignupStartsTheSagaAndReturnsUsableTokensImmediately() {
        Response response = given()
                .contentType("application/json")
                .body("""
                        {"fullName":"Meera Kulkarni","email":"meera%1$s@konkan.edu.in","password":"password123",
                         "role":"INSTITUTION_ADMIN","institutionName":"Konkan Institute of Engineering %1$s",
                         "institutionType":"ENGINEERING_COLLEGE"}
                        """.formatted(stamp))
                .post("/auth/signup");

        assertThat(response.statusCode()).isEqualTo(201);
        adminAccessToken = response.jsonPath().getString("data.accessToken");
        adminRefreshToken = response.jsonPath().getString("data.refreshToken");
        assertThat(adminAccessToken).isNotBlank();
        // Known, accepted gap (see InstitutionLinkedToAdmin's Javadoc): the very
        // first token has no institutionId claim yet — the saga hasn't landed.
        assertThat(response.jsonPath().getString("data.user.institutionId")).isNull();
    }

    @Order(2)
    @Test
    void step2_sagaCompletesAsynchronouslyThenARefreshedTokenCarriesTheInstitutionIdClaim() {
        // /auth/me always reads live from identity-service's own database,
        // independent of the JWT — so it's the reliable way to detect the
        // saga (identity-service -> core-service -> identity-service) has
        // landed, typically within milliseconds on a local Kafka.
        await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(300)).untilAsserted(() -> {
            Response me = given().header("Authorization", "Bearer " + adminAccessToken).get("/auth/me");
            assertThat(me.statusCode()).isEqualTo(200);
            assertThat(me.jsonPath().getString("data.institutionId")).isNotNull();
        });

        // The admin's FIRST token still has no institutionId claim (tokens
        // aren't re-minted retroactively) — a real frontend must refresh
        // once after institution-admin signup before attempting anything
        // institution-scoped. This is the concrete, non-cosmetic consequence
        // of choosing eventual consistency for this saga.
        Response refreshed = given()
                .contentType("application/json")
                .body("{\"refreshToken\":\"%s\"}".formatted(adminRefreshToken))
                .post("/auth/refresh");
        assertThat(refreshed.statusCode()).isEqualTo(200);
        adminAccessToken = refreshed.jsonPath().getString("data.accessToken");
        adminRefreshToken = refreshed.jsonPath().getString("data.refreshToken");
        institutionId = UUID.fromString(refreshed.jsonPath().getString("data.user.institutionId"));
        assertThat(institutionId).isNotNull();
    }

    @Order(3)
    @Test
    void step3_institutionDataIsRealInCoreServiceNotJustAPlaceholderId() {
        Response institution = given().get("/institutions/{id}", institutionId);
        assertThat(institution.statusCode()).isEqualTo(200);
        assertThat(institution.jsonPath().getString("data.displayName")).contains("Konkan Institute of Engineering");
    }

    @Order(4)
    @Test
    void step4_rivalInstitutionAdminCannotCreateARequisitionForSomeoneElsesInstitution() {
        Response rivalSignup = given()
                .contentType("application/json")
                .body("""
                        {"fullName":"Rival Admin","email":"rival%1$s@otherinstitute.edu.in","password":"password123",
                         "role":"INSTITUTION_ADMIN","institutionName":"Other Institute %1$s","institutionType":"ENGINEERING_COLLEGE"}
                        """.formatted(stamp))
                .post("/auth/signup");
        assertThat(rivalSignup.statusCode()).isEqualTo(201);
        String rivalToken = rivalSignup.jsonPath().getString("data.accessToken");

        // jobTitleId isn't resolved yet at this point in the flow — any valid-looking
        // UUID is fine here since this must be rejected on institution-access grounds
        // before the job title is ever looked up.
        Response rivalAttempt = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + rivalToken)
                .body("""
                        {"jobTitleId":"%s","engagementType":"PERMANENT","subject":"Should not be created","vacanciesCount":1}
                        """.formatted(UUID.randomUUID()))
                .post("/institutions/{id}/requisitions", institutionId);

        assertThat(rivalAttempt.statusCode()).isEqualTo(403);
    }

    @Order(5)
    @Test
    void step5_adminCreatesAndPublishesARequisitionDenormalizingRealCoreServiceData() {
        Response jobTitles = given().get("/job-titles");
        assertThat(jobTitles.statusCode()).isEqualTo(200);
        jobTitleId = jobTitles.jsonPath().getList("data", java.util.Map.class).stream()
                .filter(jt -> "assistant_professor".equals(jt.get("code")))
                .map(jt -> UUID.fromString((String) jt.get("id")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Seeded job title 'assistant_professor' not found"));

        Response created = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + adminAccessToken)
                .body("""
                        {"jobTitleId":"%s","engagementType":"PERMANENT","subject":"Mechanical Engineering",
                         "eligibilityBody":"AICTE","minQualification":"PhD or NET/SET","description":"Teach thermodynamics.",
                         "vacanciesCount":2}
                        """.formatted(jobTitleId))
                .post("/institutions/{id}/requisitions", institutionId);

        assertThat(created.statusCode()).isEqualTo(201);
        requisitionId = UUID.fromString(created.jsonPath().getString("data.id"));
        assertThat(created.jsonPath().getString("data.status")).isEqualTo("DRAFT");
        // Denormalized straight from core-service's real Institution row via CoreServiceClient —
        // not a placeholder — proves the synchronous cross-service enrichment call worked.
        assertThat(created.jsonPath().getString("data.institutionName")).contains("Konkan Institute of Engineering");

        Response published = given()
                .header("Authorization", "Bearer " + adminAccessToken)
                .patch("/requisitions/{id}/publish", requisitionId);
        assertThat(published.statusCode()).isEqualTo(200);
        assertThat(published.jsonPath().getString("data.status")).isEqualTo("PUBLISHED");
    }

    @Order(6)
    @Test
    void step6_candidateSignsUpAndSeesThePublishedJobViaHiringService() {
        Response signup = given()
                .contentType("application/json")
                .body("""
                        {"fullName":"Arjun Mehta","email":"arjun%s@example.com","password":"password123","role":"CANDIDATE"}
                        """.formatted(stamp))
                .post("/auth/signup");
        assertThat(signup.statusCode()).isEqualTo(201);
        candidateAccessToken = signup.jsonPath().getString("data.accessToken");
        candidateRefreshToken = signup.jsonPath().getString("data.refreshToken");

        Response jobsList = given().get("/jobs");
        assertThat(jobsList.statusCode()).isEqualTo(200);
        assertThat(jobsList.jsonPath().getString("data.items")).contains(requisitionId.toString());
    }

    @Order(7)
    @Test
    void step7_candidateAppliesTriggeringTheSynchronousTalentServiceCall() {
        Response applied = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + candidateAccessToken)
                .body("""
                        {"coverNote":"I would be a great fit for this role."}
                        """)
                .post("/jobs/{id}/apply", requisitionId);

        assertThat(applied.statusCode()).isEqualTo(201);
        applicationId = UUID.fromString(applied.jsonPath().getString("data.id"));
        // Denormalized via TalentServiceClient's get-or-create call at apply() time.
        assertThat(applied.jsonPath().getString("data.candidateName")).isEqualTo("Arjun Mehta");
    }

    @Order(8)
    @Test
    void step8_br02RejectsASecondActiveApplicationToTheSameRequisition() {
        Response secondApply = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + candidateAccessToken)
                .body("{\"coverNote\":\"Trying again\"}")
                .post("/jobs/{id}/apply", requisitionId);

        assertThat(secondApply.statusCode()).isEqualTo(409);
    }

    @Order(9)
    @Test
    void step9_candidateSeesTheApplicationInMyApplications() {
        Response mine = given().header("Authorization", "Bearer " + candidateAccessToken).get("/applications");
        assertThat(mine.statusCode()).isEqualTo(200);
        assertThat(mine.jsonPath().getString("data.items")).contains(applicationId.toString());
    }

    @Order(10)
    @Test
    void step10_adminMovesTheApplicationForwardThroughTheAtsPipeline() {
        Response statusUpdate = given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + adminAccessToken)
                .body("""
                        {"status":"SCREENED","note":"Strong profile match"}
                        """)
                .patch("/applications/{id}/status", applicationId);

        assertThat(statusUpdate.statusCode()).isEqualTo(200);
        assertThat(statusUpdate.jsonPath().getString("data.status")).isEqualTo("SCREENED");
    }

    @Order(11)
    @Test
    void step11_refreshTokenRotatesAndTheOldOneIsRejectedOnReuse() {
        Response refreshed = given()
                .contentType("application/json")
                .body("{\"refreshToken\":\"%s\"}".formatted(candidateRefreshToken))
                .post("/auth/refresh");
        assertThat(refreshed.statusCode()).isEqualTo(200);
        assertThat(refreshed.jsonPath().getString("data.accessToken")).isNotBlank();

        Response reused = given()
                .contentType("application/json")
                .body("{\"refreshToken\":\"%s\"}".formatted(candidateRefreshToken))
                .post("/auth/refresh");
        assertThat(reused.statusCode()).isEqualTo(401);
    }

    @Order(12)
    @Test
    void step12_kafkaToElasticsearchThePublishedRequisitionShowsUpInSearchService() {
        await().atMost(Duration.ofSeconds(20)).pollInterval(Duration.ofMillis(500)).untilAsserted(() -> {
            Response search = given().get("/search/jobs?q=Mechanical");
            assertThat(search.statusCode()).isEqualTo(200);
            assertThat(search.jsonPath().getString("data.items")).contains(requisitionId.toString());
        });
    }

    @Order(13)
    @Test
    void step13_internalEndpointsAreUnreachableThroughTheGateway() {
        // RestAssured's baseURI already includes /api/v1 — build an absolute
        // request to hit the gateway's root-level /internal/** directly,
        // matching what an actual attacker on the public edge could try.
        Response direct = given()
                .baseUri("http://localhost:8080")
                .contentType("application/json")
                .body("{\"userId\":\"%s\",\"fullName\":\"x\",\"email\":\"x@example.com\"}".formatted(UUID.randomUUID()))
                .post("/internal/candidate-profiles/get-or-create");
        assertThat(direct.statusCode()).isEqualTo(404);
    }
}
