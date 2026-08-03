package com.gurukul.api.search.consumer;

import com.gurukul.api.config.KafkaTopics;
import com.gurukul.api.hiring.event.ApplicationStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Stands in for comms-service (Architecture doc, Prompt 4), which isn't
 * built in this backend pass — logs what would become an email/SMS/push
 * notification so the event-driven wiring is demonstrably end-to-end even
 * without a real notification channel behind it yet.
 */
@Component
public class NotificationLogConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationLogConsumer.class);

    @KafkaListener(topics = KafkaTopics.APPLICATION_STATUS_CHANGED, groupId = "notification-log")
    public void onApplicationStatusChanged(ApplicationStatusChangedEvent event) {
        log.info("[notification-stub] Would notify candidateUserId={} that application {} moved {} -> {}",
                event.candidateUserId(), event.applicationId(), event.fromStatus(), event.toStatus());
    }
}
