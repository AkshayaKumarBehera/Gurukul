package com.gurukul.billing.repository;

import com.gurukul.billing.entity.RazorpayWebhookEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RazorpayWebhookEventRepository extends JpaRepository<RazorpayWebhookEvent, Long> {

    boolean existsByRazorpayEventId(String razorpayEventId);
}
