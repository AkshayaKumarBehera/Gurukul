package com.gurukul.core.event;

import com.gurukul.common.event.InstitutionLinkedToAdmin;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CoreEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CoreEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishInstitutionLinkedToAdmin(InstitutionLinkedToAdmin event) {
        kafkaTemplate.send(KafkaTopics.INSTITUTION_LINKED_TO_ADMIN, event.userId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish InstitutionLinkedToAdmin for userId={}", event.userId(), ex);
                    } else {
                        log.info("Published InstitutionLinkedToAdmin for userId={}", event.userId());
                    }
                });
    }
}
