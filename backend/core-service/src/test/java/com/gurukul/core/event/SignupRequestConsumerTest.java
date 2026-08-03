package com.gurukul.core.event;

import com.gurukul.common.enums.InstitutionType;
import com.gurukul.common.event.InstitutionAdminSignupRequested;
import com.gurukul.common.event.InstitutionLinkedToAdmin;
import com.gurukul.core.dto.InstitutionRequest;
import com.gurukul.core.dto.InstitutionResponse;
import com.gurukul.core.service.InstitutionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SignupRequestConsumerTest {

    @Mock private InstitutionService institutionService;
    @Mock private CoreEventPublisher coreEventPublisher;

    @InjectMocks
    private SignupRequestConsumer signupRequestConsumer;

    @Test
    void onSignupRequested_createsInstitutionAndPublishesLinkedEvent() {
        UUID userId = UUID.randomUUID();
        UUID institutionId = UUID.randomUUID();
        InstitutionAdminSignupRequested event = new InstitutionAdminSignupRequested(
                userId, "Konkan Institute of Engineering", InstitutionType.ENGINEERING_COLLEGE, Instant.now());

        InstitutionResponse created = new InstitutionResponse(
                institutionId, "Konkan Institute of Engineering", "Konkan Institute of Engineering",
                InstitutionType.ENGINEERING_COLLEGE.name(), "PENDING", "UNVERIFIED", null);
        when(institutionService.create(any(InstitutionRequest.class))).thenReturn(created);

        signupRequestConsumer.onSignupRequested(event);

        verify(institutionService).create(argThat(request ->
                request.legalName().equals("Konkan Institute of Engineering")
                        && request.displayName().equals("Konkan Institute of Engineering")
                        && request.institutionType() == InstitutionType.ENGINEERING_COLLEGE
                        && request.websiteUrl() == null));

        verify(coreEventPublisher).publishInstitutionLinkedToAdmin(argThat((InstitutionLinkedToAdmin linked) ->
                linked.userId().equals(userId) && linked.institutionId().equals(institutionId)));
    }
}
