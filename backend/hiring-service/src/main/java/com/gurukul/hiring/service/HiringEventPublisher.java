package com.gurukul.hiring.service;

import com.gurukul.common.event.ApplicationStatusChangedEvent;
import com.gurukul.common.event.ApplicationSubmitted;
import com.gurukul.common.event.InterviewScheduled;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.common.event.RequisitionPublishedEvent;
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

    public void publishApplicationSubmitted(ApplicationSubmitted event) {
        kafkaTemplate.send(KafkaTopics.APPLICATION_SUBMITTED, event.applicationId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish application-submitted event for {}", event.applicationId(), ex);
                    } else {
                        log.info("Published application-submitted event for {}", event.applicationId());
                    }
                });
    }

    public void publishInterviewScheduled(InterviewScheduled event) {
        kafkaTemplate.send(KafkaTopics.INTERVIEW_SCHEDULED, event.interviewId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish interview-scheduled event for {}", event.interviewId(), ex);
                    } else {
                        log.info("Published interview-scheduled event for {}", event.interviewId());
                    }
                });
    }
}
