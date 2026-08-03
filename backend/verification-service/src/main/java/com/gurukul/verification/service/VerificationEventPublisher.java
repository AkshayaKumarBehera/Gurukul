package com.gurukul.verification.service;

import com.gurukul.common.event.DocumentVerificationCompleted;
import com.gurukul.common.event.KafkaTopics;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VerificationEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(VerificationEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishDocumentVerificationCompleted(DocumentVerificationCompleted event) {
        kafkaTemplate.send(KafkaTopics.DOCUMENT_VERIFICATION_COMPLETED, event.verificationRequestId().toString(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish document-verification-completed event for {}", event.verificationRequestId(), ex);
                    } else {
                        log.info("Published document-verification-completed event for {}", event.verificationRequestId());
                    }
                });
    }
}
