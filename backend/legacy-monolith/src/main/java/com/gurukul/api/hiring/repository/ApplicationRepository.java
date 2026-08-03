package com.gurukul.api.hiring.repository;

import com.gurukul.api.hiring.entity.Application;
import com.gurukul.api.hiring.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Optional<Application> findByIdAndDeletedAtIsNull(UUID id);

    Page<Application> findAllByCandidateIdAndDeletedAtIsNull(UUID candidateId, Pageable pageable);

    Page<Application> findAllByRequisitionIdAndDeletedAtIsNull(UUID requisitionId, Pageable pageable);

    boolean existsByRequisitionIdAndCandidateIdAndStatusNotInAndDeletedAtIsNull(
            UUID requisitionId, UUID candidateId, java.util.Collection<ApplicationStatus> excludedStatuses);
}
