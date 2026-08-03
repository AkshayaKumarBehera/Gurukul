package com.gurukul.search;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;

/**
 * Component scan must explicitly include {@code com.gurukul.common} — it's
 * a sibling package tree, not a sub-package of {@code com.gurukul.search},
 * so Spring Boot's default single-package scan would silently miss it.
 * Every other service's main class follows this same pattern.
 */
@SpringBootApplication
@ComponentScan(basePackages = {"com.gurukul.common", "com.gurukul.search"})
public class SearchServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(SearchServiceApplication.class, args);
    }
}
