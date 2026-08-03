package com.gurukul.api.hiring.repository;

import com.gurukul.api.hiring.entity.JobTitle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface JobTitleRepository extends JpaRepository<JobTitle, UUID> {
}
