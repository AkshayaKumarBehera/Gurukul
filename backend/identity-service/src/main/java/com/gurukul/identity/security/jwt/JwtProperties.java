package com.gurukul.identity.security.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The issuing side — secret plus both TTLs. Every other service only ever
 * binds gurukul-common's {@code JwtValidationProperties} (secret only);
 * this fuller record stays identity-service-only since no other service
 * issues tokens. Both bind from the same {@code gurukul.jwt.secret}
 * property/env var.
 */
@ConfigurationProperties(prefix = "gurukul.jwt")
public record JwtProperties(
        String secret,
        long accessTokenTtlMinutes,
        long refreshTokenTtlDays) {
}
