package com.gurukul.billing.service;

import com.gurukul.billing.dto.PlanLimitCheckResponse;
import com.gurukul.billing.dto.SubscriptionResponse;
import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionPlan;
import com.gurukul.billing.entity.SubscriptionStatus;
import com.gurukul.billing.entity.SubscriptionStatusHistory;
import com.gurukul.billing.repository.SubscriptionPlanRepository;
import com.gurukul.billing.repository.SubscriptionRepository;
import com.gurukul.billing.repository.SubscriptionStatusHistoryRepository;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ConflictException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Recurring-billing subscriptions, backed by Razorpay's Subscriptions API
 * (NOT the Orders API — a one-time Order has no notion of a recurring
 * billing cycle, invoices, or auto-charging a saved payment method on a
 * schedule, all of which a real subscription-billing product needs; see
 * {@code com.razorpay.RazorpayClient#subscriptions}, backed by
 * {@code POST /v1/subscriptions} in Razorpay's own API).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class SubscriptionService {

    /** TRIALING/ACTIVE/PAST_DUE — mirrors the DB's partial unique index (ux_subscriptions_institution_active) exactly. */
    private static final List<SubscriptionStatus> LIVE_STATUSES =
            List.of(SubscriptionStatus.TRIALING, SubscriptionStatus.ACTIVE, SubscriptionStatus.PAST_DUE);

    private final SubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository subscriptionPlanRepository;
    private final SubscriptionStatusHistoryRepository historyRepository;
    private final RazorpayClient razorpayClient;

    /**
     * Creates a Razorpay Subscription and a local {@code Subscription} row
     * in {@code TRIALING}. {@code total_count: 12} is an MVP placeholder
     * (12 monthly cycles before Razorpay requires a fresh subscription) —
     * revisit once plan billing periods (monthly vs annual) are wired to an
     * actual choice at subscribe time.
     */
    public SubscriptionResponse subscribe(UUID institutionId, UserPrincipal caller, UUID planId) {
        assertInstitutionAccess(institutionId, caller);

        SubscriptionPlan plan = subscriptionPlanRepository.findByIdAndDeletedAtIsNull(planId)
                .orElseThrow(() -> ResourceNotFoundException.of("SubscriptionPlan", planId));
        if (!plan.isActive()) {
            throw new BadRequestException("Plan is not active: " + planId);
        }

        subscriptionRepository.findByInstitutionIdAndStatusInAndDeletedAtIsNull(institutionId, LIVE_STATUSES)
                .ifPresent(existing -> {
                    throw new ConflictException(
                            "Institution already has a live subscription (id=" + existing.getId() + ", status=" + existing.getStatus() + ")");
                });

        JSONObject payload = new JSONObject();
        // Razorpay's plan_id must reference a Plan resource created on Razorpay's
        // own side (their Plans API/dashboard), not our local SubscriptionPlan's
        // UUID — see SubscriptionPlan.razorpayPlanId's javadoc. Falling back to
        // our own id keeps this call structurally correct end-to-end for unit
        // testing; it will 400 against the real API until an operator sets
        // razorpayPlanId on the row.
        payload.put("plan_id", plan.getRazorpayPlanId() != null ? plan.getRazorpayPlanId() : plan.getId().toString());
        payload.put("total_count", 12);
        payload.put("customer_notify", 1);
        payload.put("notes", new JSONObject()
                .put("institutionId", institutionId.toString())
                .put("gurukulPlanId", plan.getId().toString()));

        com.razorpay.Subscription razorpaySubscription;
        try {
            razorpaySubscription = razorpayClient.subscriptions.create(payload);
        } catch (RazorpayException e) {
            throw new BadRequestException("Failed to create Razorpay subscription: " + e.getMessage());
        }

        Subscription subscription = Subscription.builder()
                .institutionId(institutionId)
                .plan(plan)
                .status(SubscriptionStatus.TRIALING)
                .razorpaySubscriptionId((String) razorpaySubscription.get("id"))
                .build();
        subscription = subscriptionRepository.save(subscription);
        recordHistory(subscription.getId(), null, SubscriptionStatus.TRIALING, caller.getId(), "Subscription created");

        String checkoutUrl = razorpaySubscription.has("short_url") ? (String) razorpaySubscription.get("short_url") : null;
        return SubscriptionResponse.from(subscription, checkoutUrl);
    }

    @Transactional(readOnly = true)
    public SubscriptionResponse getForInstitution(UUID institutionId, UserPrincipal caller) {
        assertInstitutionAccess(institutionId, caller);
        Subscription subscription = subscriptionRepository
                .findByInstitutionIdAndStatusInAndDeletedAtIsNull(institutionId, LIVE_STATUSES)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for institution: " + institutionId));
        return SubscriptionResponse.from(subscription, null);
    }

    public SubscriptionResponse cancel(UUID institutionId, UserPrincipal caller, String reason) {
        assertInstitutionAccess(institutionId, caller);
        Subscription subscription = subscriptionRepository
                .findByInstitutionIdAndStatusInAndDeletedAtIsNull(institutionId, LIVE_STATUSES)
                .orElseThrow(() -> new ResourceNotFoundException("No active subscription for institution: " + institutionId));

        SubscriptionStatus previous = subscription.getStatus();
        subscription.setStatus(SubscriptionStatus.CANCELLED);
        subscription.setCancelledAt(java.time.Instant.now());
        subscription.setCancelReason(reason);
        subscriptionRepository.save(subscription);
        recordHistory(subscription.getId(), previous, SubscriptionStatus.CANCELLED, caller.getId(), reason);

        // Best-effort: cancel the Razorpay-side subscription too, but don't let
        // a Razorpay-side failure block our own (authoritative) cancellation —
        // a subsequent webhook, if any, will just be a no-op against an
        // already-CANCELLED local row.
        if (subscription.getRazorpaySubscriptionId() != null) {
            try {
                JSONObject params = new JSONObject().put("cancel_at_cycle_end", false);
                razorpayClient.subscriptions.cancel(subscription.getRazorpaySubscriptionId(), params);
            } catch (RazorpayException e) {
                log.warn("Failed to cancel Razorpay-side subscription {}: {}", subscription.getRazorpaySubscriptionId(), e.getMessage());
            }
        }

        return SubscriptionResponse.from(subscription, null);
    }

    /**
     * No active/trialing subscription at all => allowed (MVP choice: don't
     * hard-block an institution that hasn't picked a plan yet during
     * onboarding). {@code maxActiveRequisitions == null} => unlimited.
     */
    @Transactional(readOnly = true)
    public PlanLimitCheckResponse checkPlanLimits(UUID institutionId, int currentActiveRequisitionCount) {
        var liveSubscription = subscriptionRepository
                .findByInstitutionIdAndStatusInAndDeletedAtIsNull(institutionId, LIVE_STATUSES);
        if (liveSubscription.isEmpty()) {
            return new PlanLimitCheckResponse(true, "No active subscription — not yet enforced for onboarding institutions");
        }

        SubscriptionPlan plan = liveSubscription.get().getPlan();
        Integer max = plan.getMaxActiveRequisitions();
        if (max == null) {
            return new PlanLimitCheckResponse(true, "Unlimited active requisitions on plan " + plan.getName());
        }

        boolean allowed = currentActiveRequisitionCount < max;
        String reason = allowed
                ? "Within plan limit (%d/%d) on plan %s".formatted(currentActiveRequisitionCount, max, plan.getName())
                : "Plan limit reached (%d active requisitions) on plan %s".formatted(max, plan.getName());
        return new PlanLimitCheckResponse(allowed, reason);
    }

    /** PLATFORM_OPS may act on any institution; everyone else only their own (mirrors RequisitionService's idiom). */
    private void assertInstitutionAccess(UUID institutionId, UserPrincipal caller) {
        if (caller.hasRole("PLATFORM_OPS")) {
            return;
        }
        if (caller.getInstitutionId() == null || !caller.getInstitutionId().equals(institutionId)) {
            throw new AccessDeniedException("You do not administer this institution");
        }
    }

    private void recordHistory(UUID subscriptionId, SubscriptionStatus from, SubscriptionStatus to, UUID actorUserId, String note) {
        historyRepository.save(SubscriptionStatusHistory.builder()
                .subscriptionId(subscriptionId)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorUserId)
                .note(note)
                .build());
    }
}
