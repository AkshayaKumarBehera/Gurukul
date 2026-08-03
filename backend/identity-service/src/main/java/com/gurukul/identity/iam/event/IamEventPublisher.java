package com.gurukul.identity.iam.event;

import com.gurukul.common.event.InstitutionAdminSignupRequested;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class IamEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(IamEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishInstitutionAdminSignupRequested(InstitutionAdminSignupRequested event) {
        kafkaTemplate.send(KafkaTopics.INSTITUTION_ADMIN_SIGNUP_REQUESTED, event.userId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish InstitutionAdminSignupRequested for userId={}", event.userId(), ex);
                    } else {
                        log.info("Published InstitutionAdminSignupRequested for userId={}", event.userId());
                    }
                });
    }
}
