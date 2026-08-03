package com.gurukul.billing.repository;

import com.gurukul.billing.entity.Subscription;
import com.gurukul.billing.entity.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    Optional<Subscription> findByIdAndDeletedAtIsNull(UUID id);

    /** TRIALING/ACTIVE/PAST_DUE — mirrors the partial unique index in V1__init.sql exactly. */
    Optional<Subscription> findByInstitutionIdAndStatusInAndDeletedAtIsNull(UUID institutionId, List<SubscriptionStatus> statuses);

    Optional<Subscription> findByRazorpaySubscriptionId(String razorpaySubscriptionId);
}
