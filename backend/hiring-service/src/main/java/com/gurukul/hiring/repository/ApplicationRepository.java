package com.gurukul.hiring.repository;

import com.gurukul.hiring.entity.Application;
import com.gurukul.hiring.entity.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Optional<Application> findByIdAndDeletedAtIsNull(UUID id);

    Page<Application> findAllByCandidateProfileIdAndDeletedAtIsNull(UUID candidateProfileId, Pageable pageable);

    Page<Application> findAllByRequisitionIdAndDeletedAtIsNull(UUID requisitionId, Pageable pageable);

    boolean existsByRequisitionIdAndCandidateProfileIdAndStatusNotInAndDeletedAtIsNull(
            UUID requisitionId, UUID candidateProfileId, java.util.Collection<ApplicationStatus> excludedStatuses);
}
