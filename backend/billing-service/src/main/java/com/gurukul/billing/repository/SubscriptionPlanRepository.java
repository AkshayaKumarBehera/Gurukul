package com.gurukul.billing.repository;

import com.gurukul.billing.entity.SubscriptionPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, UUID> {

    List<SubscriptionPlan> findAllByIsActiveTrueAndDeletedAtIsNull();

    Optional<SubscriptionPlan> findByIdAndDeletedAtIsNull(UUID id);
}
