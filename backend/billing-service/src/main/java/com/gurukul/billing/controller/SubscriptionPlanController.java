package com.gurukul.billing.controller;

import com.gurukul.billing.dto.SubscriptionPlanResponse;
import com.gurukul.billing.service.SubscriptionPlanService;
import com.gurukul.common.dto.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/subscription-plans")
@RequiredArgsConstructor
@Tag(name = "Subscription Plans", description = "Billable tiers institutions can subscribe to")
public class SubscriptionPlanController {

    private final SubscriptionPlanService subscriptionPlanService;

    @GetMapping
    @Operation(summary = "List active subscription plans", description = "Authenticated — any logged-in user may browse plans, no role restriction.")
    public ApiResponse<List<SubscriptionPlanResponse>> list() {
        return ApiResponse.of(subscriptionPlanService.list());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a subscription plan by id")
    public ApiResponse<SubscriptionPlanResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(subscriptionPlanService.get(id));
    }
}
