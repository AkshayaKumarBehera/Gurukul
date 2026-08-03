package com.gurukul.billing.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gurukul.billing.config.RazorpayProperties;
import com.gurukul.billing.entity.Payment;
import com.gurukul.billing.entity.PaymentStatus;
import com.gurukul.billing.entity.RazorpayWebhookEvent;
import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionStatus;
import com.gurukul.billing.entity.SubscriptionStatusHistory;
import com.gurukul.billing.repository.PaymentRepository;
import com.gurukul.billing.repository.RazorpayWebhookEventRepository;
import com.gurukul.billing.repository.SubscriptionRepository;
import com.gurukul.billing.repository.SubscriptionStatusHistoryRepository;
import com.gurukul.common.exception.BadRequestException;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Set;

/**
 * Handles Razorpay's server-to-server webhook callbacks. Two concerns, in
 * strict order:
 *
 * <ol>
 *   <li><b>Authenticity</b> — verified via the SDK's own
 *       {@link Utils#verifyWebhookSignature}, never a hand-rolled HMAC. A
 *       failure here throws {@link BadRequestException} (=> HTTP 400 in
 *       {@code GlobalExceptionHandler}), deliberately NOT a 5xx — Razorpay
 *       redelivers on any non-2xx or timeout, and a payload that fails
 *       signature verification once will fail it forever, so a 5xx would
 *       just invite endless useless retries.</li>
 *   <li><b>Idempotency</b> — {@code razorpayEventId} is inserted into
 *       {@code razorpay_webhook_events} (unique constraint) BEFORE any
 *       processing happens. A redelivered event either short-circuits on the
 *       {@code existsBy} check, or — if two redeliveries race past that
 *       check concurrently — loses on the DB's own unique constraint,
 *       caught here as {@link DataIntegrityViolationException}. Either path
 *       is a true no-op: the two most important event types
 *       (payment.captured, payment.failed) are handled below; anything else
 *       is logged and ignored (documented MVP scope, not exhaustive webhook
 *       coverage).</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class RazorpayWebhookService {

    private static final Set<String> HANDLED_EVENT_TYPES = Set.of("payment.captured", "payment.failed");

    private final RazorpayWebhookEventRepository webhookEventRepository;
    private final PaymentRepository paymentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionStatusHistoryRepository historyRepository;
    private final RazorpayProperties razorpayProperties;
    private final ObjectMapper objectMapper;

    public void handleWebhook(String rawPayload, String signatureHeader) {
        verifySignature(rawPayload, signatureHeader);

        JsonNode root = parsePayload(rawPayload);
        String eventId = textOrNull(root, "id");
        String eventType = textOrNull(root, "event");
        if (eventId == null || eventType == null) {
            throw new BadRequestException("Webhook payload missing top-level 'id'/'event' fields");
        }

        if (webhookEventRepository.existsByRazorpayEventId(eventId)) {
            log.info("Ignoring redelivered Razorpay webhook event {} ({}) — already processed", eventId, eventType);
            return;
        }

        RazorpayWebhookEvent event;
        try {
            event = webhookEventRepository.save(RazorpayWebhookEvent.builder()
                    .razorpayEventId(eventId)
                    .eventType(eventType)
                    .payload(rawPayload)
                    .build());
        } catch (DataIntegrityViolationException e) {
            // Lost a race against a concurrent redelivery of the same event —
            // whichever request won is responsible for processing it.
            log.info("Concurrent redelivery of Razorpay webhook event {} ({}) — yielding, not reprocessing", eventId, eventType);
            return;
        }

        if (HANDLED_EVENT_TYPES.contains(eventType)) {
            JsonNode paymentEntity = root.path("payload").path("payment").path("entity");
            switch (eventType) {
                case "payment.captured" -> handlePaymentCaptured(paymentEntity);
                case "payment.failed" -> handlePaymentFailed(paymentEntity);
                default -> { /* unreachable — guarded by HANDLED_EVENT_TYPES */ }
            }
        } else {
            log.info("Received Razorpay webhook event type {} ({}) — no handler wired up, recording only", eventType, eventId);
        }

        event.setProcessedAt(Instant.now());
        webhookEventRepository.save(event);
    }

    private void verifySignature(String rawPayload, String signatureHeader) {
        if (signatureHeader == null || signatureHeader.isBlank()) {
            throw new BadRequestException("Missing X-Razorpay-Signature header");
        }
        boolean verified;
        try {
            verified = Utils.verifyWebhookSignature(rawPayload, signatureHeader, razorpayProperties.getWebhookSecret());
        } catch (RazorpayException e) {
            throw new BadRequestException("Unable to verify Razorpay webhook signature: " + e.getMessage());
        }
        if (!verified) {
            throw new BadRequestException("Invalid Razorpay webhook signature");
        }
    }

    private JsonNode parsePayload(String rawPayload) {
        try {
            return objectMapper.readTree(rawPayload);
        } catch (Exception e) {
            throw new BadRequestException("Malformed Razorpay webhook payload: " + e.getMessage());
        }
    }

    /**
     * MVP scope: this assumes the Payment row already exists (created by an
     * order/invoice-creation flow that is out of scope for this pass — this
     * service only reacts to Razorpay's own webhooks, it does not originate
     * orders). If no matching row is found, the event is logged and dropped
     * rather than fabricating one from webhook data alone.
     */
    private void handlePaymentCaptured(JsonNode paymentEntity) {
        String orderId = textOrNull(paymentEntity, "order_id");
        String paymentId = textOrNull(paymentEntity, "id");
        if (orderId == null) {
            log.warn("payment.captured webhook missing order_id — cannot match a local Payment row");
            return;
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
        if (payment == null) {
            log.warn("payment.captured webhook for unknown razorpayOrderId={} — no local Payment row to update", orderId);
            return;
        }

        payment.setRazorpayPaymentId(paymentId);
        payment.setStatus(PaymentStatus.CAPTURED);
        payment.setPaidAt(Instant.now());
        payment.setRazorpaySignatureVerified(true);
        payment.setMethod(textOrNull(paymentEntity, "method"));
        paymentRepository.save(payment);

        Subscription subscription = payment.getSubscription();
        if (subscription != null
                && (subscription.getStatus() == SubscriptionStatus.TRIALING || subscription.getStatus() == SubscriptionStatus.PAST_DUE)) {
            SubscriptionStatus previous = subscription.getStatus();
            subscription.setStatus(SubscriptionStatus.ACTIVE);
            subscriptionRepository.save(subscription);
            historyRepository.save(SubscriptionStatusHistory.builder()
                    .subscriptionId(subscription.getId())
                    .fromStatus(previous)
                    .toStatus(SubscriptionStatus.ACTIVE)
                    .changedBy(null) // system/webhook-driven, not a user action
                    .note("Activated by Razorpay payment.captured webhook (paymentId=" + paymentId + ")")
                    .build());
        }
    }

    private void handlePaymentFailed(JsonNode paymentEntity) {
        String orderId = textOrNull(paymentEntity, "order_id");
        if (orderId == null) {
            log.warn("payment.failed webhook missing order_id — cannot match a local Payment row");
            return;
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
        if (payment == null) {
            log.warn("payment.failed webhook for unknown razorpayOrderId={} — no local Payment row to update", orderId);
            return;
        }

        payment.setStatus(PaymentStatus.FAILED);
        String failureReason = textOrNull(paymentEntity, "error_description");
        payment.setFailureReason(failureReason != null ? failureReason : "Razorpay reported payment.failed with no error_description");
        paymentRepository.save(payment);
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }
}
