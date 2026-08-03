package com.gurukul.billing.repository;

import com.gurukul.billing.entity.SubscriptionStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionStatusHistoryRepository extends JpaRepository<SubscriptionStatusHistory, Long> {
}
