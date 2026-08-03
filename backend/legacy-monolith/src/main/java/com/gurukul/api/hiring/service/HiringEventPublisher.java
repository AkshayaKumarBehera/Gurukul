package com.gurukul.api.hiring.service;

import com.gurukul.api.config.KafkaTopics;
import com.gurukul.api.hiring.event.ApplicationStatusChangedEvent;
import com.gurukul.api.hiring.event.RequisitionPublishedEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HiringEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(HiringEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishRequisitionPublished(RequisitionPublishedEvent event) {
        kafkaTemplate.send(KafkaTopics.REQUISITION_PUBLISHED, event.requisitionId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish requisition-published event for {}", event.requisitionId(), ex);
                    } else {
                        log.info("Published requisition-published event for {}", event.requisitionId());
                    }
                });
    }

    public void publishApplicationStatusChanged(ApplicationStatusChangedEvent event) {
        kafkaTemplate.send(KafkaTopics.APPLICATION_STATUS_CHANGED, event.applicationId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish application-status-changed event for {}", event.applicationId(), ex);
                    } else {
                        log.info("Published application-status-changed event for {}", event.applicationId());
                    }
                });
    }
}
