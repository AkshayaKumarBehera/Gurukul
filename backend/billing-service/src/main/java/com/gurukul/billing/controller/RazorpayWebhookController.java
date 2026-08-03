package com.gurukul.billing.controller;

import com.gurukul.billing.service.RazorpayWebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public (see SecurityConfig's PUBLIC_WEBHOOK_PATH carve-out) — Razorpay
 * calls this directly with no user JWT. Authenticity comes entirely from
 * the X-Razorpay-Signature HMAC header, verified inside
 * {@link RazorpayWebhookService} using the SDK's own
 * {@code Utils.verifyWebhookSignature}.
 */
@RestController
@RequestMapping("/api/v1/billing/webhooks/razorpay")
@RequiredArgsConstructor
@Tag(name = "Razorpay Webhooks", description = "Public — verified by HMAC signature, not JWT")
public class RazorpayWebhookController {

    private final RazorpayWebhookService razorpayWebhookService;

    @PostMapping
    @Operation(summary = "Razorpay webhook callback", description = "Verifies X-Razorpay-Signature, then idempotently processes payment.captured / payment.failed events.")
    public void handleWebhook(
            @RequestBody String rawPayload,
            @RequestHeader("X-Razorpay-Signature") String signature) {
        razorpayWebhookService.handleWebhook(rawPayload, signature);
    }
}
