package com.gurukul.api.hiring.repository;

import com.gurukul.api.hiring.entity.ApplicationStageHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ApplicationStageHistoryRepository extends JpaRepository<ApplicationStageHistory, Long> {

    List<ApplicationStageHistory> findAllByApplicationIdOrderByChangedAtAsc(UUID applicationId);
}
