package com.gurukul.verification.config;

import com.gurukul.common.event.KafkaTopics;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic documentVerificationCompletedTopic() {
        return TopicBuilder.name(KafkaTopics.DOCUMENT_VERIFICATION_COMPLETED).partitions(3).replicas(1).build();
    }
}
