package com.gurukul.billing.controller;

import com.gurukul.billing.dto.CancelRequest;
import com.gurukul.billing.dto.PlanLimitCheckResponse;
import com.gurukul.billing.dto.SubscribeRequest;
import com.gurukul.billing.dto.SubscriptionResponse;
import com.gurukul.billing.service.SubscriptionService;
import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/institutions/{institutionId}/billing")
@RequiredArgsConstructor
@Tag(name = "Billing", description = "Per-institution subscriptions against Razorpay")
public class SubscriptionController {

    private final SubscriptionService subscriptionService;

    @PostMapping("/subscribe")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
    @Operation(summary = "Subscribe an institution to a plan", description = "Creates a Razorpay subscription and a local TRIALING row. institutionId must match the caller's own institution unless PLATFORM_OPS.")
    public ApiResponse<SubscriptionResponse> subscribe(
            @PathVariable UUID institutionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SubscribeRequest request) {
        return ApiResponse.of(subscriptionService.subscribe(institutionId, principal, request.planId()), "Subscription created");
    }

    @GetMapping("/subscription")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Get the institution's current live subscription")
    public ApiResponse<SubscriptionResponse> getSubscription(
            @PathVariable UUID institutionId, @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.of(subscriptionService.getForInstitution(institutionId, principal));
    }

    @PostMapping("/cancel")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
    @Operation(summary = "Cancel the institution's current live subscription")
    public ApiResponse<SubscriptionResponse> cancel(
            @PathVariable UUID institutionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CancelRequest request) {
        return ApiResponse.of(subscriptionService.cancel(institutionId, principal, request.reason()), "Subscription cancelled");
    }

    @GetMapping("/plan-limit-check")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Check whether the institution's plan allows one more active requisition",
            description = "Consulted by hiring-service before allowing a new requisition to go live (a later integration step — not yet wired up).")
    public ApiResponse<PlanLimitCheckResponse> checkPlanLimit(
            @PathVariable UUID institutionId, @RequestParam int activeRequisitionCount) {
        return ApiResponse.of(subscriptionService.checkPlanLimits(institutionId, activeRequisitionCount));
    }
}
