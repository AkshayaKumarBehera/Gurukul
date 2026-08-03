package com.gurukul.identity.config;

import com.gurukul.common.event.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Declares the topic identity-service publishes to; core-service declares INSTITUTION_LINKED_TO_ADMIN. */
@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic institutionAdminSignupRequestedTopic() {
        return TopicBuilder.name(KafkaTopics.INSTITUTION_ADMIN_SIGNUP_REQUESTED).partitions(3).replicas(1).build();
    }
}
