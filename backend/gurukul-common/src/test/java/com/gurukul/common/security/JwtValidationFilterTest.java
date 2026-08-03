package com.gurukul.common.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The highest-risk new code in the microservice split — every service's
 * auth depends on this filter correctly reconstructing a {@link UserPrincipal}
 * from nothing but a validated token's claims, with zero database access.
 */
class JwtValidationFilterTest {

    private static final String SECRET = "test-secret-at-least-256-bits-long-for-hmac-sha-signing-0123456789";
    private final JwtValidationProperties properties = new JwtValidationProperties(SECRET);
    private final JwtValidationFilter filter = new JwtValidationFilter(properties);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes());
    }

    private String issueToken(UUID userId, String email, String fullName, List<String> roles, UUID institutionId) {
        var builder = Jwts.builder()
                .subject(userId.toString())
                .claim("email", email)
                .claim("fullName", fullName)
                .claim("roles", roles)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plus(Duration.ofMinutes(15))));
        if (institutionId != null) {
            builder.claim("institutionId", institutionId.toString());
        }
        return builder.signWith(signingKey()).compact();
    }

    @Test
    void buildsUserPrincipalFromTokenClaimsAloneNoDatabaseInvolved() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID institutionId = UUID.randomUUID();
        String token = issueToken(userId, "meera@konkan.edu.in", "Meera Kulkarni",
                List.of("ROLE_INSTITUTION_ADMIN"), institutionId);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        var auth = SecurityContextHolder.getContext().getAuthentication();
        assertThat(auth).isNotNull();
        var principal = (UserPrincipal) auth.getPrincipal();
        assertThat(principal.getId()).isEqualTo(userId);
        assertThat(principal.getEmail()).isEqualTo("meera@konkan.edu.in");
        assertThat(principal.getFullName()).isEqualTo("Meera Kulkarni");
        assertThat(principal.getInstitutionId()).isEqualTo(institutionId);
        assertThat(principal.hasRole("INSTITUTION_ADMIN")).isTrue();
        assertThat(principal.hasRole("CANDIDATE")).isFalse();
    }

    @Test
    void candidateTokenHasNullInstitutionId() throws Exception {
        UUID userId = UUID.randomUUID();
        String token = issueToken(userId, "arjun@example.com", "Arjun Mehta", List.of("ROLE_CANDIDATE"), null);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        var principal = (UserPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        assertThat(principal.getInstitutionId()).isNull();
        assertThat(principal.hasRole("CANDIDATE")).isTrue();
    }

    @Test
    void rejectsATokenSignedWithADifferentSecret() throws Exception {
        SecretKey wrongKey = Keys.hmacShaKeyFor("a-completely-different-secret-key-that-is-also-long-enough".getBytes());
        String token = Jwts.builder()
                .subject(UUID.randomUUID().toString())
                .claim("email", "attacker@example.com")
                .claim("fullName", "Attacker")
                .claim("roles", List.of("ROLE_PLATFORM_OPS"))
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plus(Duration.ofMinutes(15))))
                .signWith(wrongKey)
                .compact();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        UUID userId = UUID.randomUUID();
        String expiredToken = Jwts.builder()
                .subject(userId.toString())
                .claim("email", "arjun@example.com")
                .claim("fullName", "Arjun Mehta")
                .claim("roles", List.of("ROLE_CANDIDATE"))
                .issuedAt(Date.from(Instant.now().minus(Duration.ofHours(1))))
                .expiration(Date.from(Instant.now().minus(Duration.ofMinutes(1))))
                .signWith(signingKey())
                .compact();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + expiredToken);
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void requestsWithNoAuthorizationHeaderPassThroughUnauthenticated() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }
}
