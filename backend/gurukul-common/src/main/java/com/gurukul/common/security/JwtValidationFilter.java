package com.gurukul.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * The stateless-auth half of the split: every service except
 * identity-service uses this instead of a live database lookup. Verifies
 * the token's signature and expiry, then builds {@link UserPrincipal}
 * entirely from the token's own claims — {@code sub} (user id), {@code email},
 * {@code fullName}, {@code roles}, and (if present) {@code institutionId}, all
 * embedded by identity-service's {@code JwtService} at issue time.
 *
 * <p>No database, no HTTP call to identity-service, on any request this
 * filter handles — that's what makes this cheap enough to run on every
 * request across every service. The tradeoff (revocation only takes
 * effect once a token expires, not immediately) is documented on
 * {@link UserPrincipal}.
 */
@RequiredArgsConstructor
public class JwtValidationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtValidationFilter.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtValidationProperties properties;

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(properties.secret().getBytes());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith(BEARER_PREFIX) && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                authenticate(header.substring(BEARER_PREFIX.length()));
            } catch (JwtException | IllegalArgumentException e) {
                log.debug("Rejected invalid access token: {}", e.getMessage());
            }
        }
        chain.doFilter(request, response);
    }

    private void authenticate(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();

        UUID userId = UUID.fromString(claims.getSubject());
        String email = claims.get("email", String.class);
        String fullName = claims.get("fullName", String.class);
        String institutionIdClaim = claims.get("institutionId", String.class);
        UUID institutionId = institutionIdClaim != null ? UUID.fromString(institutionIdClaim) : null;

        @SuppressWarnings("unchecked")
        List<String> roleAuthorities = claims.get("roles", List.class);
        Set<GrantedAuthority> authorities = roleAuthorities.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());

        UserPrincipal principal = new UserPrincipal(userId, email, fullName, institutionId, authorities);
        var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
