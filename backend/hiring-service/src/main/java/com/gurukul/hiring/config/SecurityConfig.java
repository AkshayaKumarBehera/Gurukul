package com.gurukul.hiring.config;

import com.gurukul.common.security.InternalApiKeyFilter;
import com.gurukul.common.security.JwtValidationFilter;
import com.gurukul.common.security.JwtValidationProperties;
import com.gurukul.common.security.RestAuthenticationEntryPoint;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * hiring-service never checks a password or issues a token — it only
 * validates one already issued by identity-service, hence no
 * DaoAuthenticationProvider/AuthenticationManager/oauth2Login here (contrast
 * the monolith's original SecurityConfig, or identity-service's).
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtValidationProperties jwtValidationProperties;
    private final RestAuthenticationEntryPoint restAuthenticationEntryPoint;

    @Value("${gurukul.internal-api-key}")
    private String internalApiKey;

    private static final String INTERNAL_PATH_PREFIX = "/internal";

    /** Job listings and the job-title taxonomy are the only public reads hiring-service still owns. */
    private static final String[] PUBLIC_GET_ENDPOINTS = {
            "/api/v1/jobs/**",
            "/api/v1/job-titles/**",
    };

    private static final String[] PUBLIC_ENDPOINTS = {
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health/**",
    };

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET_ENDPOINTS).permitAll()
                        .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                        // InternalApiKeyFilter is the only gate on /internal/** — no UserPrincipal/JWT
                        // is ever involved on this path (matches talent-service's own SecurityConfig).
                        .requestMatchers(INTERNAL_PATH_PREFIX + "/**").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(restAuthenticationEntryPoint))
                .addFilterBefore(new JwtValidationFilter(jwtValidationProperties), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new InternalApiKeyFilter(internalApiKey, INTERNAL_PATH_PREFIX), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setExposedHeaders(List.of("X-Correlation-Id"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
