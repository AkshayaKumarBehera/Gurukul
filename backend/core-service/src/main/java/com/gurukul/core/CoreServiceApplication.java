package com.gurukul.core;

import com.gurukul.common.security.JwtValidationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.ComponentScan;

/**
 * Component scan must explicitly include {@code com.gurukul.common} — it's
 * a sibling package tree, not a sub-package of {@code com.gurukul.core}, so
 * Spring Boot's default single-package scan would silently miss
 * {@code GlobalExceptionHandler}, {@code RequestCorrelationFilter}, and
 * {@code RestAuthenticationEntryPoint}. Every other service's main class
 * follows this same pattern.
 *
 * <p>Unlike identity-service, core-service only ever validates a JWT it
 * didn't issue — no {@code JwtProperties} (the issuing-side config) needed here.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.gurukul.common", "com.gurukul.core"})
@EnableConfigurationProperties(JwtValidationProperties.class)
public class CoreServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }
}
