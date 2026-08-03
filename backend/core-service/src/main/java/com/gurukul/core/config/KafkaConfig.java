package com.gurukul.core.config;

import com.gurukul.common.event.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Declares the topic core-service publishes to; identity-service declares INSTITUTION_ADMIN_SIGNUP_REQUESTED. */
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic institutionLinkedToAdminTopic() {
        return TopicBuilder.name(KafkaTopics.INSTITUTION_LINKED_TO_ADMIN).partitions(3).replicas(1).build();
    }
}
