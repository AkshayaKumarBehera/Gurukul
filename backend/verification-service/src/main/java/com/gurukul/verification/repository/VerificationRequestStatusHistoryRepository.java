package com.gurukul.verification.repository;

import com.gurukul.verification.entity.VerificationRequestStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VerificationRequestStatusHistoryRepository extends JpaRepository<VerificationRequestStatusHistory, Long> {
}
