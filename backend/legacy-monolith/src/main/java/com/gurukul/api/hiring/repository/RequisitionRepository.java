package com.gurukul.api.hiring.repository;

import com.gurukul.api.hiring.entity.Requisition;
import com.gurukul.api.hiring.entity.RequisitionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RequisitionRepository extends JpaRepository<Requisition, UUID> {

    Optional<Requisition> findByIdAndDeletedAtIsNull(UUID id);

    Page<Requisition> findAllByStatusAndDeletedAtIsNull(RequisitionStatus status, Pageable pageable);

    Page<Requisition> findAllByInstitutionIdAndDeletedAtIsNull(UUID institutionId, Pageable pageable);
}
