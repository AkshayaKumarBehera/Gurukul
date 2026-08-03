package com.gurukul.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gurukul.common.exception.ErrorResponse;
import com.gurukul.common.logging.RequestCorrelationFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Registering {@code oauth2Login()} (identity-service only) pulls in Spring
 * Security's default {@code LoginUrlAuthenticationEntryPoint}, which
 * redirects an unauthenticated request to an HTML login page (302) — the
 * right behavior for a browser app, the wrong one for a stateless JSON
 * API. This returns the same {@link ErrorResponse} shape as
 * {@code GlobalExceptionHandler} instead, so every 401 in every service
 * looks identical regardless of which layer raised it.
 */
@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws java.io.IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        ErrorResponse body = new ErrorResponse(
                Instant.now(),
                HttpStatus.UNAUTHORIZED.value(),
                HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                "Authentication is required to access this resource",
                request.getRequestURI(),
                MDC.get(RequestCorrelationFilter.MDC_KEY),
                null);
        response.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
