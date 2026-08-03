package com.gurukul.api.hiring.repository;

import com.gurukul.api.hiring.entity.RequisitionStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RequisitionStatusHistoryRepository extends JpaRepository<RequisitionStatusHistory, Long> {

    List<RequisitionStatusHistory> findAllByRequisitionIdOrderByChangedAtAsc(UUID requisitionId);
}
