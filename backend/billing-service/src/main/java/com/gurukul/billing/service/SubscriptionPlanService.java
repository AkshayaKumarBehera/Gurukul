package com.gurukul.billing.service;

import com.gurukul.billing.dto.SubscriptionPlanResponse;
import com.gurukul.billing.repository.SubscriptionPlanRepository;
import com.gurukul.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubscriptionPlanService {

    private final SubscriptionPlanRepository subscriptionPlanRepository;

    /** Any authenticated user may browse plans — enforced at the controller/SecurityConfig level, not here. */
    public List<SubscriptionPlanResponse> list() {
        return subscriptionPlanRepository.findAllByIsActiveTrueAndDeletedAtIsNull().stream()
                .map(SubscriptionPlanResponse::from)
                .toList();
    }

    public SubscriptionPlanResponse get(UUID id) {
        return subscriptionPlanRepository.findByIdAndDeletedAtIsNull(id)
                .map(SubscriptionPlanResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("SubscriptionPlan", id));
    }
}
