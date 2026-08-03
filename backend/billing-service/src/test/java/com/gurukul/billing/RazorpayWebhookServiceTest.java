package com.gurukul.billing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gurukul.billing.config.RazorpayProperties;
import com.gurukul.billing.entity.Payment;
import com.gurukul.billing.entity.PaymentStatus;
import com.gurukul.billing.entity.RazorpayWebhookEvent;
import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionPlan;
import com.gurukul.billing.entity.SubscriptionStatus;
import com.gurukul.billing.repository.PaymentRepository;
import com.gurukul.billing.repository.RazorpayWebhookEventRepository;
import com.gurukul.billing.repository.SubscriptionRepository;
import com.gurukul.billing.repository.SubscriptionStatusHistoryRepository;
import com.gurukul.billing.service.RazorpayWebhookService;
import com.gurukul.common.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Deliberately signs test payloads with the real HMAC-SHA256 algorithm
 * {@code com.razorpay.Utils.verifyWebhookSignature} uses internally (see
 * that SDK class's {@code getHash}), rather than mocking the SDK's static
 * method — this exercises the actual signature-verification code path end
 * to end instead of assuming its behavior.
 */
@ExtendWith(MockitoExtension.class)
class RazorpayWebhookServiceTest {

    private static final String WEBHOOK_SECRET = "test-webhook-secret";

    @Mock private RazorpayWebhookEventRepository webhookEventRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private SubscriptionRepository subscriptionRepository;
    @Mock private SubscriptionStatusHistoryRepository historyRepository;
    @Mock private RazorpayProperties razorpayProperties;

    private RazorpayWebhookService razorpayWebhookService;

    @BeforeEach
    void setUp() {
        razorpayWebhookService = new RazorpayWebhookService(
                webhookEventRepository, paymentRepository, subscriptionRepository, historyRepository,
                razorpayProperties, new ObjectMapper());
        when(razorpayProperties.getWebhookSecret()).thenReturn(WEBHOOK_SECRET);
    }

    private static String sign(String payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] hash = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) {
            String h = Integer.toHexString(0xff & b);
            if (h.length() == 1) hex.append('0');
            hex.append(h);
        }
        return hex.toString();
    }

    @Test
    void handleWebhook_throwsBadRequestOnInvalidSignatureAndNeverTouchesTheDatabase() {
        String payload = "{\"id\":\"evt_1\",\"event\":\"payment.captured\"}";

        assertThatThrownBy(() -> razorpayWebhookService.handleWebhook(payload, "not-a-real-signature"))
                .isInstanceOf(BadRequestException.class);

        verifyNoInteractions(webhookEventRepository, paymentRepository, subscriptionRepository, historyRepository);
    }

    @Test
    void handleWebhook_aRedeliveredEventIdIsATrueNoOpAndIsNeverReprocessed() throws Exception {
        String payload = "{\"id\":\"evt_dup\",\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"pay_1\",\"order_id\":\"order_1\"}}}}";
        String signature = sign(payload, WEBHOOK_SECRET);
        when(webhookEventRepository.existsByRazorpayEventId("evt_dup")).thenReturn(true);

        razorpayWebhookService.handleWebhook(payload, signature);

        verify(webhookEventRepository, never()).save(any());
        verifyNoInteractions(paymentRepository, subscriptionRepository, historyRepository);
    }

    @Test
    void handleWebhook_paymentCapturedCapturesThePaymentAndActivatesATrialingSubscription() throws Exception {
        String payload = "{\"id\":\"evt_captured\",\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"pay_1\",\"order_id\":\"order_1\",\"method\":\"card\"}}}}";
        String signature = sign(payload, WEBHOOK_SECRET);

        SubscriptionPlan plan = SubscriptionPlan.builder().id(UUID.randomUUID()).name("GROWTH").tier("GROWTH").build();
        Subscription subscription = Subscription.builder().id(UUID.randomUUID()).plan(plan).status(SubscriptionStatus.TRIALING).build();
        Payment payment = Payment.builder().id(UUID.randomUUID()).subscription(subscription)
                .razorpayOrderId("order_1").status(PaymentStatus.CREATED).build();

        when(webhookEventRepository.existsByRazorpayEventId("evt_captured")).thenReturn(false);
        when(webhookEventRepository.save(any(RazorpayWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.findByRazorpayOrderId("order_1")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(subscriptionRepository.save(any(Subscription.class))).thenAnswer(inv -> inv.getArgument(0));

        razorpayWebhookService.handleWebhook(payload, signature);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payment.isRazorpaySignatureVerified()).isTrue();
        assertThat(payment.getMethod()).isEqualTo("card");
        assertThat(payment.getPaidAt()).isNotNull();
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.ACTIVE);

        verify(historyRepository).save(argThat(h -> h.getFromStatus() == SubscriptionStatus.TRIALING && h.getToStatus() == SubscriptionStatus.ACTIVE));
        verify(webhookEventRepository, times(2)).save(any(RazorpayWebhookEvent.class));
    }

    @Test
    void handleWebhook_paymentFailedMarksThePaymentFailedWithTheReportedReason() throws Exception {
        String payload = "{\"id\":\"evt_failed\",\"event\":\"payment.failed\",\"payload\":{\"payment\":{\"entity\":"
                + "{\"id\":\"pay_2\",\"order_id\":\"order_2\",\"error_description\":\"Insufficient funds\"}}}}";
        String signature = sign(payload, WEBHOOK_SECRET);

        Payment payment = Payment.builder().id(UUID.randomUUID()).razorpayOrderId("order_2").status(PaymentStatus.CREATED).build();

        when(webhookEventRepository.existsByRazorpayEventId("evt_failed")).thenReturn(false);
        when(webhookEventRepository.save(any(RazorpayWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentRepository.findByRazorpayOrderId("order_2")).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        razorpayWebhookService.handleWebhook(payload, signature);

        assertThat(payment.getStatus()).isEqualTo(PaymentStatus.FAILED);
        assertThat(payment.getFailureReason()).isEqualTo("Insufficient funds");
        verifyNoInteractions(subscriptionRepository, historyRepository);
    }
}
