package com.gurukul.billing;

import com.gurukul.billing.dto.PlanLimitCheckResponse;
import com.gurukul.billing.dto.SubscriptionResponse;
import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionPlan;
import com.gurukul.billing.entity.SubscriptionStatus;
import com.gurukul.billing.repository.SubscriptionPlanRepository;
import com.gurukul.billing.repository.SubscriptionRepository;
import com.gurukul.billing.repository.SubscriptionStatusHistoryRepository;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.billing.service.SubscriptionService;
import com.razorpay.RazorpayClient;
import com.razorpay.SubscriptionClient;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubscriptionServiceTest {

    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SubscriptionPlanRepository subscriptionPlanRepository;
    @Mock private SubscriptionStatusHistoryRepository historyRepository;
    @Mock private RazorpayClient razorpayClient;
    @Mock private SubscriptionClient subscriptionClient;

    @InjectMocks
    private SubscriptionService subscriptionService;

    private UUID institutionId;
    private UUID planId;
    private SubscriptionPlan plan;

    private static UserPrincipal principal(UUID institutionId, String... roles) {
        Set<GrantedAuthority> authorities = new HashSet<>();
        for (String role : roles) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
        }
        return new UserPrincipal(UUID.randomUUID(), "admin@example.com", "Admin User", institutionId, authorities);
    }

    @BeforeEach
    void setUp() {
        institutionId = UUID.randomUUID();
        planId = UUID.randomUUID();

        // razorpayClient.subscriptions is a public field on the real SDK class
        // (not accessed through a getter) — assigning it directly on the mock
        // is how we intercept SubscriptionService's razorpayClient.subscriptions.create(...) call.
        razorpayClient.subscriptions = subscriptionClient;

        plan = SubscriptionPlan.builder()
                .id(planId)
                .name("GROWTH")
                .tier("GROWTH")
                .priceMonthlyMinorUnits(999900L)
                .priceAnnualMinorUnits(9999900L)
                .currency("INR")
                .isActive(true)
                .build();
    }

    @Test
    void subscribe_createsATrialingSubscriptionWithTheRazorpaySubscriptionIdAndCheckoutUrl() throws Exception {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");

        when(subscriptionPlanRepository.findByIdAndDeletedAtIsNull(planId)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.empty());

        JSONObject razorpayResponseJson = new JSONObject();
        razorpayResponseJson.put("id", "sub_test123");
        razorpayResponseJson.put("short_url", "https://rzp.io/i/testurl");
        com.razorpay.Subscription razorpayResponse = new com.razorpay.Subscription(razorpayResponseJson);
        when(subscriptionClient.create(any(JSONObject.class))).thenReturn(razorpayResponse);

        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> {
            Subscription s = inv.getArgument(0);
            s.setId(UUID.randomUUID());
            return s;
        });

        SubscriptionResponse response = subscriptionService.subscribe(institutionId, caller, planId);

        assertThat(response.status()).isEqualTo(SubscriptionStatus.TRIALING);
        assertThat(response.razorpaySubscriptionId()).isEqualTo("sub_test123");
        assertThat(response.checkoutUrl()).isEqualTo("https://rzp.io/i/testurl");
        assertThat(response.planId()).isEqualTo(planId);

        verify(historyRepository).save(argThat(h -> h.getFromStatus() == null && h.getToStatus() == SubscriptionStatus.TRIALING));
    }

    @Test
    void subscribe_rejectsWhenInstitutionAlreadyHasALiveSubscription() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        Subscription existing = Subscription.builder().id(UUID.randomUUID()).institutionId(institutionId).status(SubscriptionStatus.ACTIVE).build();

        when(subscriptionPlanRepository.findByIdAndDeletedAtIsNull(planId)).thenReturn(Optional.of(plan));
        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> subscriptionService.subscribe(institutionId, caller, planId))
                .isInstanceOf(ConflictException.class);

        verifyNoInteractions(subscriptionClient);
        verify(subscriptionRepository, never()).save(any());
    }

    @Test
    void subscribe_rejectsAnInactivePlan() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        plan.setActive(false);
        when(subscriptionPlanRepository.findByIdAndDeletedAtIsNull(planId)).thenReturn(Optional.of(plan));

        assertThatThrownBy(() -> subscriptionService.subscribe(institutionId, caller, planId))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(subscriptionClient, subscriptionRepository);
    }

    @Test
    void subscribe_rejectsACallerFromADifferentInstitution() {
        UserPrincipal caller = principal(UUID.randomUUID(), "INSTITUTION_ADMIN");

        assertThatThrownBy(() -> subscriptionService.subscribe(institutionId, caller, planId))
                .isInstanceOf(AccessDeniedException.class);

        verifyNoInteractions(subscriptionPlanRepository, subscriptionRepository, subscriptionClient);
    }

    @Test
    void cancel_transitionsALiveSubscriptionToCancelledAndRecordsHistory() {
        UserPrincipal caller = principal(institutionId, "INSTITUTION_ADMIN");
        Subscription subscription = Subscription.builder()
                .id(UUID.randomUUID())
                .institutionId(institutionId)
                .plan(plan)
                .status(SubscriptionStatus.ACTIVE)
                .razorpaySubscriptionId("sub_test123")
                .build();

        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.of(subscription));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        SubscriptionResponse response = subscriptionService.cancel(institutionId, caller, "No longer needed");

        assertThat(response.status()).isEqualTo(SubscriptionStatus.CANCELLED);
        assertThat(response.cancelReason()).isEqualTo("No longer needed");
        assertThat(subscription.getCancelledAt()).isNotNull();

        verify(historyRepository).save(argThat(h -> h.getFromStatus() == SubscriptionStatus.ACTIVE && h.getToStatus() == SubscriptionStatus.CANCELLED));
    }

    @Test
    void checkPlanLimits_nullMaxActiveRequisitionsMeansUnlimitedRegardlessOfCount() {
        plan.setMaxActiveRequisitions(null);
        Subscription liveSubscription = Subscription.builder().id(UUID.randomUUID()).institutionId(institutionId).plan(plan).status(SubscriptionStatus.ACTIVE).build();
        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.of(liveSubscription));

        PlanLimitCheckResponse response = subscriptionService.checkPlanLimits(institutionId, 999);

        assertThat(response.allowed()).isTrue();
    }

    @Test
    void checkPlanLimits_respectsASetMaxActiveRequisitions() {
        plan.setMaxActiveRequisitions(5);
        Subscription liveSubscription = Subscription.builder().id(UUID.randomUUID()).institutionId(institutionId).plan(plan).status(SubscriptionStatus.ACTIVE).build();
        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.of(liveSubscription));

        assertThat(subscriptionService.checkPlanLimits(institutionId, 4).allowed()).isTrue();
        assertThat(subscriptionService.checkPlanLimits(institutionId, 5).allowed()).isFalse();
    }

    @Test
    void checkPlanLimits_noLiveSubscriptionIsAllowedByDefault() {
        when(subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(eq(institutionId), any()))
                .thenReturn(Optional.empty());

        PlanLimitCheckResponse response = subscriptionService.checkPlanLimits(institutionId, 100);

        assertThat(response.allowed()).isTrue();
        assertThat(response.reason()).contains("No active subscription");
    }
}
