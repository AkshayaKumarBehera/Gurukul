package com.gurukul.comms;

import com.gurukul.common.security.JwtValidationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;

/**
 * Component scan must explicitly include {@code com.gurukul.common} — it's
 * a sibling package tree, not a sub-package of {@code com.gurukul.comms}, so
 * Spring Boot's default single-package scan would silently miss
 * {@code GlobalExceptionHandler}, {@code RequestCorrelationFilter}, and
 * {@code RestAuthenticationEntryPoint}. Every other service's main class
 * follows this same pattern.
 *
 * <p>comms-service is a pure background Kafka consumer — no controllers, no
 * user-facing endpoints. {@link JwtValidationProperties} is still bound
 * because {@code SecurityConfig} wires {@code JwtValidationFilter} in
 * defensively, matching the minimal baseline every other service carries,
 * even though nothing calls an authenticated endpoint here day-to-day.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.gurukul.common", "com.gurukul.comms"})
@EnableConfigurationProperties(JwtValidationProperties.class)
public class CommsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CommsServiceApplication.class, args);
    }
}
