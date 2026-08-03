package com.gurukul.hiring.repository;

import com.gurukul.hiring.entity.InterviewStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface InterviewStatusHistoryRepository extends JpaRepository<InterviewStatusHistory, Long> {

    List<InterviewStatusHistory> findAllByInterviewIdOrderByChangedAtAsc(UUID interviewId);
}
