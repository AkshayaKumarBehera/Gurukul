package com.gurukul.core.event;

import com.gurukul.common.event.InstitutionAdminSignupRequested;
import com.gurukul.common.event.InstitutionLinkedToAdmin;
import com.gurukul.common.event.KafkaTopics;
import com.gurukul.core.dto.InstitutionRequest;
import com.gurukul.core.dto.InstitutionResponse;
import com.gurukul.core.service.InstitutionService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * The initiating side is {@code AuthService.signup()} in identity-service; this
 * is the completion side of the institution-admin signup saga. Creates a
 * minimal {@code Institution} (legalName=displayName=institutionName, no
 * website URL — this is signup-time provisioning, not the full admin form)
 * and replies with {@link InstitutionLinkedToAdmin} so identity-service can
 * set {@code User.institutionId}.
 */
@Component
@RequiredArgsConstructor
public class SignupRequestConsumer {

    private static final Logger log = LoggerFactory.getLogger(SignupRequestConsumer.class);

    private final InstitutionService institutionService;
    private final CoreEventPublisher coreEventPublisher;

    @KafkaListener(topics = KafkaTopics.INSTITUTION_ADMIN_SIGNUP_REQUESTED, groupId = "core-institution-signup")
    @Transactional
    public void onSignupRequested(InstitutionAdminSignupRequested event) {
        log.info("Received InstitutionAdminSignupRequested for userId={}, institutionName={}",
                event.userId(), event.institutionName());

        InstitutionResponse created = institutionService.create(new InstitutionRequest(
                event.institutionName(), event.institutionName(), event.institutionType(), null));

        coreEventPublisher.publishInstitutionLinkedToAdmin(new InstitutionLinkedToAdmin(event.userId(), created.id()));

        log.info("Completed institution-admin signup saga for userId={}, institutionId={}",
                event.userId(), created.id());
    }
}
