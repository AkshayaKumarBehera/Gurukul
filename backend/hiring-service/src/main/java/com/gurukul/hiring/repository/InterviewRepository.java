package com.gurukul.hiring.repository;

import com.gurukul.hiring.entity.Interview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InterviewRepository extends JpaRepository<Interview, UUID> {

    Optional<Interview> findByIdAndDeletedAtIsNull(UUID id);

    List<Interview> findAllByApplicationIdAndDeletedAtIsNullOrderByScheduledAtAsc(UUID applicationId);
}
