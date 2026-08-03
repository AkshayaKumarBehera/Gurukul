package com.gurukul.comms.config;

import com.gurukul.common.security.JwtValidationFilter;
import com.gurukul.common.security.JwtValidationProperties;
import com.gurukul.common.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * comms-service has no REST controllers of its own — it is a pure background
 * Kafka consumer (see the {@code consumer} package) with no user-facing
 * endpoints today. This filter chain exists defensively rather than out of
 * necessity: gurukul-common declares {@code spring-boot-starter-security} as
 * a non-optional dependency (for {@link JwtValidationFilter}, used by every
 * OTHER service's real APIs), and that autoconfiguration locks down every
 * endpoint by default (including printing a random generated password to the
 * logs at startup) if left unconfigured.
 *
 * <p>Actuator health stays public for the docker-compose healthcheck;
 * everything else requires a valid JWT, matching the same minimal baseline
 * every other service carries (talent-service's {@code SecurityConfig}) —
 * deliberately not the wide-open {@code anyRequest().permitAll()} pattern
 * search-service uses, since that pattern exists there specifically because
 * search-service has genuinely public endpoints, which comms-service does
 * not (and never will, being endpoint-less).
 */
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtValidationProperties jwtValidationProperties;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    private static final String[] PUBLIC_ENDPOINTS = {
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health/**",
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(restAuthenticationEntryPoint))
                .addFilterBefore(new JwtValidationFilter(jwtValidationProperties), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
