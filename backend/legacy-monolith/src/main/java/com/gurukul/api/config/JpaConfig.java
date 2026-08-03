package com.gurukul.api.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/** Turns on {@code @CreatedDate}/{@code @LastModifiedDate} handling for {@link com.gurukul.api.common.entity.BaseEntity}. */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
