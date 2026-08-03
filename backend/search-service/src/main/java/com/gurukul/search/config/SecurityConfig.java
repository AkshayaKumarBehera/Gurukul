package com.gurukul.search.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/**
 * search-service has no protected endpoints and declares no security starter
 * of its own — but it depends on gurukul-common, which pulls in
 * spring-boot-starter-security transitively (for JwtValidationFilter etc.,
 * used by the OTHER services). That's enough to put Spring Security's
 * autoconfiguration on this service's classpath too, and left unconfigured
 * it locks down every endpoint by default and prints a random generated
 * password to the logs at startup. This class exists purely to opt back out
 * of that default-deny posture and make {@code GET /api/v1/search/jobs}
 * public again, as it always was in the monolith.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        return http.build();
    }
}
