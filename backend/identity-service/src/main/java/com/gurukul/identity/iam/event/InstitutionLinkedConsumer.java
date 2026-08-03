package com.gurukul.identity.iam.event;

import com.gurukul.common.event.InstitutionLinkedToAdmin;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.identity.iam.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The completion side of the institution-admin signup saga (see
 * {@code AuthService.signup()} for the initiating side). core-service
 * consumes {@code InstitutionAdminSignupRequested}, creates the
 * {@code Institution}, and publishes this event; this sets
 * {@code User.institutionId} once it lands.
 */
@Component
@RequiredArgsConstructor
public class InstitutionLinkedConsumer {

    private static final Logger log = LoggerFactory.getLogger(InstitutionLinkedConsumer.class);

    private final UserRepository userRepository;

    @KafkaListener(topics = KafkaTopics.INSTITUTION_LINKED_TO_ADMIN, groupId = "identity-institution-link")
    @Transactional
    public void onInstitutionLinked(InstitutionLinkedToAdmin event) {
        userRepository.findById(event.userId()).ifPresentOrElse(
                user -> {
                    user.setInstitutionId(event.institutionId());
                    userRepository.save(user);
                    log.info("Linked userId={} to institutionId={}", event.userId(), event.institutionId());
                },
                () -> log.warn("InstitutionLinkedToAdmin for unknown userId={}", event.userId()));
    }
}
