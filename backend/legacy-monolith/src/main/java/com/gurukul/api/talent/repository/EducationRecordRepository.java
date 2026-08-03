package com.gurukul.api.talent.repository;

import com.gurukul.api.talent.entity.EducationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EducationRecordRepository extends JpaRepository<EducationRecord, UUID> {

    List<EducationRecord> findAllByCandidateId(UUID candidateId);
}
