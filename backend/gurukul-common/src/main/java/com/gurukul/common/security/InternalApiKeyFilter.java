package com.gurukul.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Guards a service's {@code /internal/**} endpoints with a shared-secret
 * header, proportionate to this project's stage — a real service mesh /
 * mTLS setup is more than this needs right now. Only wire this into
 * services that actually expose sensitive internal endpoints (today:
 * talent-service's get-or-create-candidate-profile, which accepts
 * caller-asserted user data and creates state on someone's behalf).
 * core-service's institution/campus lookups stay on the existing public
 * GET pattern and need no internal auth at all.
 *
 * <p>The gateway must never route {@code /internal/**} — this filter is
 * the second layer, not the only one; the first is that path never being
 * reachable from outside the internal network in the first place.
 */
public class InternalApiKeyFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-Internal-Api-Key";

    private final String expectedApiKey;
    private final String protectedPathPrefix;

    public InternalApiKeyFilter(String expectedApiKey, String protectedPathPrefix) {
        this.expectedApiKey = expectedApiKey;
        this.protectedPathPrefix = protectedPathPrefix;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getRequestURI().startsWith(protectedPathPrefix)) {
            String provided = request.getHeader(HEADER);
            if (provided == null || !constantTimeEquals(provided, expectedApiKey)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Missing or invalid internal API key");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
