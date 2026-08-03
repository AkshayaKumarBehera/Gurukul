package com.gurukul.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gurukul.api.hiring.repository.JobTitleRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.elasticsearch.ElasticsearchContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Drives the whole backend through real HTTP calls against a real Postgres,
 * Redis, Kafka, and Elasticsearch (all Testcontainers) — signup through to
 * search, exactly the path the Next.js frontend (Prompt 9) would take once
 * wired to this API instead of its local mock data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class EndToEndFlowIT {

    @Container
    static org.testcontainers.containers.PostgreSQLContainer<?> postgres =
            new org.testcontainers.containers.PostgreSQLContainer<>("postgres:16")
                    .withDatabaseName("gurukul_test")
                    .withUsername("gurukul")
                    .withPassword("gurukul");

    @Container
    static GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("apache/kafka:3.8.1"));

    @Container
    static ElasticsearchContainer elasticsearch =
            new ElasticsearchContainer(DockerImageName.parse("docker.elastic.co/elasticsearch/elasticsearch:8.15.3"))
                    .withEnv("xpack.security.enabled", "false")
                    .withEnv("discovery.type", "single-node");

    @DynamicPropertySource
    static void overrideProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));

        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);

        registry.add("spring.elasticsearch.uris", () -> "http://" + elasticsearch.getHttpHostAddress());
    }

    @Autowired
    TestRestTemplate rest;

    @Autowired
    JobTitleRepository jobTitleRepository;

    static UUID institutionId;
    static UUID jobTitleId;

    @BeforeAll
    static void ensureContainersShareLogicalStartOrder() {
        // @Container fields start in parallel by default via @Testcontainers;
        // no extra wiring needed here, this just documents that assumption.
    }

    private final ObjectMapper mapper = new ObjectMapper();

    private HttpHeaders jsonHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = jsonHeaders();
        headers.setBearerAuth(token);
        return headers;
    }

    @Test
    void candidateJourney_signupToApplyToSearch() throws Exception {
        // ---- fixture: grab a seeded job title ----
        jobTitleId = jobTitleRepository.findAll().stream()
                .filter(jt -> "assistant_professor".equals(jt.getCode()))
                .findFirst()
                .orElseThrow()
                .getId();

        // ---- institution admin signs up; signup auto-creates and links the institution ----
        String adminBody = """
                {"fullName":"Meera Kulkarni","email":"meera@konkan.edu.in","password":"password123","role":"INSTITUTION_ADMIN",
                 "institutionName":"Konkan Institute of Engineering","institutionType":"ENGINEERING_COLLEGE"}
                """;
        ResponseEntity<String> adminSignup = rest.postForEntity(
                "/api/v1/auth/signup", new HttpEntity<>(adminBody, jsonHeaders()), String.class);
        assertThat(adminSignup.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode adminSignupJson = mapper.readTree(adminSignup.getBody());
        String adminToken = adminSignupJson.at("/data/accessToken").asText();
        institutionId = UUID.fromString(adminSignupJson.at("/data/user/institutionId").asText());

        // ---- a second institution admin must not be able to act on the first admin's institution ----
        String rivalAdminBody = """
                {"fullName":"Rival Admin","email":"rival@otherinstitute.edu.in","password":"password123","role":"INSTITUTION_ADMIN",
                 "institutionName":"Other Institute","institutionType":"ENGINEERING_COLLEGE"}
                """;
        ResponseEntity<String> rivalSignup = rest.postForEntity(
                "/api/v1/auth/signup", new HttpEntity<>(rivalAdminBody, jsonHeaders()), String.class);
        assertThat(rivalSignup.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String rivalToken = mapper.readTree(rivalSignup.getBody()).at("/data/accessToken").asText();

        String rivalAttemptBody = """
                {"jobTitleId":"%s","engagementType":"PERMANENT","subject":"Should not be created","vacanciesCount":1}
                """.formatted(jobTitleId);
        ResponseEntity<String> rivalAttempt = rest.exchange(
                "/api/v1/institutions/{id}/requisitions", HttpMethod.POST,
                new HttpEntity<>(rivalAttemptBody, authHeaders(rivalToken)), String.class, institutionId);
        assertThat(rivalAttempt.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        // ---- admin creates and publishes a requisition ----
        String reqBody = """
                {"jobTitleId":"%s","engagementType":"PERMANENT","subject":"Mechanical Engineering",
                 "eligibilityBody":"AICTE","minQualification":"PhD or NET/SET","description":"Teach thermodynamics.",
                 "vacanciesCount":2}
                """.formatted(jobTitleId);
        ResponseEntity<String> created = rest.exchange(
                "/api/v1/institutions/{id}/requisitions", HttpMethod.POST,
                new HttpEntity<>(reqBody, authHeaders(adminToken)), String.class, institutionId);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        JsonNode createdJson = mapper.readTree(created.getBody());
        String requisitionId = createdJson.at("/data/id").asText();
        assertThat(createdJson.at("/data/status").asText()).isEqualTo("DRAFT");

        ResponseEntity<String> published = rest.exchange(
                "/api/v1/requisitions/{id}/publish", HttpMethod.PATCH,
                new HttpEntity<>(null, authHeaders(adminToken)), String.class, requisitionId);
        assertThat(published.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mapper.readTree(published.getBody()).at("/data/status").asText()).isEqualTo("PUBLISHED");

        // ---- candidate signs up, sees the job via the DB-backed list, applies ----
        String candidateBody = """
                {"fullName":"Arjun Mehta","email":"arjun@example.com","password":"password123","role":"CANDIDATE"}
                """;
        ResponseEntity<String> candidateSignup = rest.postForEntity(
                "/api/v1/auth/signup", new HttpEntity<>(candidateBody, jsonHeaders()), String.class);
        assertThat(candidateSignup.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String candidateToken = mapper.readTree(candidateSignup.getBody()).at("/data/accessToken").asText();
        String candidateRefreshToken = mapper.readTree(candidateSignup.getBody()).at("/data/refreshToken").asText();

        ResponseEntity<String> jobsList = rest.getForEntity("/api/v1/jobs", String.class);
        assertThat(jobsList.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mapper.readTree(jobsList.getBody()).at("/data/items").toString()).contains(requisitionId);

        String applyBody = """
                {"coverNote":"I would be a great fit for this role."}
                """;
        ResponseEntity<String> applied = rest.exchange(
                "/api/v1/jobs/{id}/apply", HttpMethod.POST,
                new HttpEntity<>(applyBody, authHeaders(candidateToken)), String.class, requisitionId);
        assertThat(applied.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String applicationId = mapper.readTree(applied.getBody()).at("/data/id").asText();

        // BR-02: a second application to the same requisition is rejected while the first is still active.
        ResponseEntity<String> secondApply = rest.exchange(
                "/api/v1/jobs/{id}/apply", HttpMethod.POST,
                new HttpEntity<>(applyBody, authHeaders(candidateToken)), String.class, requisitionId);
        assertThat(secondApply.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // ---- candidate sees it in "my applications" ----
        ResponseEntity<String> myApplications = rest.exchange(
                "/api/v1/applications", HttpMethod.GET, new HttpEntity<>(authHeaders(candidateToken)), String.class);
        assertThat(myApplications.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(myApplications.getBody()).contains(applicationId);

        // ---- admin moves the application forward; candidate refresh-token rotation still works ----
        String statusBody = """
                {"status":"SCREENED","note":"Strong profile match"}
                """;
        ResponseEntity<String> statusUpdate = rest.exchange(
                "/api/v1/applications/{id}/status", HttpMethod.PATCH,
                new HttpEntity<>(statusBody, authHeaders(adminToken)), String.class, applicationId);
        assertThat(statusUpdate.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mapper.readTree(statusUpdate.getBody()).at("/data/status").asText()).isEqualTo("SCREENED");

        String refreshBody = "{\"refreshToken\":\"%s\"}".formatted(candidateRefreshToken);
        ResponseEntity<String> refreshed = rest.postForEntity(
                "/api/v1/auth/refresh", new HttpEntity<>(refreshBody, jsonHeaders()), String.class);
        assertThat(refreshed.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(mapper.readTree(refreshed.getBody()).at("/data/accessToken").asText()).isNotBlank();

        // The rotated-out refresh token must now be rejected (reuse detection).
        ResponseEntity<String> reusedOldToken = rest.postForEntity(
                "/api/v1/auth/refresh", new HttpEntity<>(refreshBody, jsonHeaders()), String.class);
        assertThat(reusedOldToken.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        // ---- Kafka -> Elasticsearch: the published requisition should show up in search ----
        await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
            ResponseEntity<String> search = rest.getForEntity("/api/v1/search/jobs?q=Mechanical", String.class);
            assertThat(search.getStatusCode()).isEqualTo(HttpStatus.OK);
            assertThat(search.getBody()).contains(requisitionId);
        });
    }
}
