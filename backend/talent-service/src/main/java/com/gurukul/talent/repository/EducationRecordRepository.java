package com.gurukul.talent.repository;

import com.gurukul.talent.entity.EducationRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EducationRecordRepository extends JpaRepository<EducationRecord, UUID> {

    List<EducationRecord> findAllByCandidateId(UUID candidateId);
}
