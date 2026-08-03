package com.gurukul.verification.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Enables {@code @CreatedDate}/{@code @LastModifiedDate} on BaseEntity (gurukul-common). */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
