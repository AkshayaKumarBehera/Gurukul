package com.gurukul.identity.security.jwt;

import com.gurukul.common.security.UserPrincipal;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Issuing-only now — token *validation* for inbound requests (including
 * identity-service's own {@code GET /auth/me}) goes through
 * gurukul-common's {@code JwtValidationFilter}, same as every other
 * service. This class is used exclusively by {@code AuthController}'s
 * signup/login/refresh flow and {@code OAuth2LoginSuccessHandler}.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String REFRESH_KEY_PREFIX = "refresh-token:";
    private static final String CLAIM_EMAIL = "email";
    private static final String CLAIM_FULL_NAME = "fullName";
    private static final String CLAIM_ROLES = "roles";
    private static final String CLAIM_INSTITUTION_ID = "institutionId";

    private final JwtProperties properties;
    private final StringRedisTemplate redisTemplate;

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(properties.secret().getBytes());
    }

    public String generateAccessToken(UserPrincipal principal) {
        Instant now = Instant.now();
        List<String> roles = principal.getAuthorities().stream()
                .map(Object::toString)
                .collect(Collectors.toList());

        var builder = Jwts.builder()
                .subject(principal.getId().toString())
                .claim(CLAIM_EMAIL, principal.getEmail())
                .claim(CLAIM_FULL_NAME, principal.getFullName())
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()))));
        if (principal.getInstitutionId() != null) {
            builder.claim(CLAIM_INSTITUTION_ID, principal.getInstitutionId().toString());
        }
        return builder.signWith(signingKey()).compact();
    }

    public String issueRefreshToken(UUID userId) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                REFRESH_KEY_PREFIX + token,
                userId.toString(),
                Duration.ofDays(properties.refreshTokenTtlDays()));
        return token;
    }

    public Optional<RotatedRefreshToken> rotateRefreshToken(String oldToken) {
        String key = REFRESH_KEY_PREFIX + oldToken;
        String userId = redisTemplate.opsForValue().get(key);
        if (userId == null) {
            return Optional.empty();
        }
        redisTemplate.delete(key);
        String newToken = issueRefreshToken(UUID.fromString(userId));
        return Optional.of(new RotatedRefreshToken(UUID.fromString(userId), newToken));
    }

    public void revokeRefreshToken(String token) {
        redisTemplate.delete(REFRESH_KEY_PREFIX + token);
    }

    public record RotatedRefreshToken(UUID userId, String newToken) {
    }
}
