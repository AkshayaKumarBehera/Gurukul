package com.gurukul.api.core.repository;

import com.gurukul.api.core.entity.Campus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CampusRepository extends JpaRepository<Campus, UUID> {

    List<Campus> findAllByInstitutionIdAndDeletedAtIsNull(UUID institutionId);
}
