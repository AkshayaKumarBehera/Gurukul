package com.gurukul.api.security.jwt;

import com.gurukul.api.security.UserPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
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
 * Issues and validates the platform's own JWT access tokens, and manages
 * refresh tokens as Redis-backed, single-use, rotating opaque strings —
 * the "iam.sessions" idea from the Database Design (Prompt 3), implemented
 * with Redis instead of a Postgres table since sessions are short-lived,
 * high-churn data that doesn't need to survive a full DB backup/restore.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    private static final String REFRESH_KEY_PREFIX = "refresh-token:";
    private static final String CLAIM_ROLES = "roles";
    private static final String CLAIM_EMAIL = "email";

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

        return Jwts.builder()
                .subject(principal.getId().toString())
                .claim(CLAIM_EMAIL, principal.getEmail())
                .claim(CLAIM_ROLES, roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(properties.accessTokenTtlMinutes()))))
                .signWith(signingKey())
                .compact();
    }

    /** @return the userId encoded in a valid, non-expired access token. */
    public UUID parseAndValidate(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return UUID.fromString(claims.getSubject());
        } catch (ExpiredJwtException e) {
            throw new JwtException("Access token expired");
        }
    }

    public String issueRefreshToken(UUID userId) {
        String token = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                REFRESH_KEY_PREFIX + token,
                userId.toString(),
                Duration.ofDays(properties.refreshTokenTtlDays()));
        return token;
    }

    /**
     * Validates and rotates a refresh token: the old token is deleted and a new
     * one issued in the same call, so a stolen-and-replayed token is caught the
     * next time the legitimate client tries to use its (now-deleted) copy.
     */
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
