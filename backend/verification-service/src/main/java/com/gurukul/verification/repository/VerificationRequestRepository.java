package com.gurukul.verification.repository;

import com.gurukul.verification.entity.VerificationRequest;
import com.gurukul.verification.entity.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface VerificationRequestRepository extends JpaRepository<VerificationRequest, UUID> {

    Optional<VerificationRequest> findByIdAndDeletedAtIsNull(UUID id);

    Page<VerificationRequest> findAllByDeletedAtIsNull(Pageable pageable);

    Page<VerificationRequest> findAllByStatusAndDeletedAtIsNull(VerificationStatus status, Pageable pageable);
}
