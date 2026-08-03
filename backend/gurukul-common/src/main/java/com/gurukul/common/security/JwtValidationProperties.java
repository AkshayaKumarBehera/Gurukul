package com.gurukul.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The verify-only half of the JWT config, bound from the same
 * {@code gurukul.jwt.secret} property every service shares (env
 * {@code JWT_SECRET}). identity-service additionally binds the fuller
 * issuing-side {@code JwtProperties} (secret + both TTLs) for its own
 * token-issuing {@code JwtService} — that record intentionally stays in
 * identity-service, not here, since no other service issues tokens.
 */
@ConfigurationProperties(prefix = "gurukul.jwt")
public record JwtValidationProperties(String secret) {
}
