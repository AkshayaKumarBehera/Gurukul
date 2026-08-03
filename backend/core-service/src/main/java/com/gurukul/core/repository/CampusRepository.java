package com.gurukul.core.repository;

import com.gurukul.core.entity.Campus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CampusRepository extends JpaRepository<Campus, UUID> {

    List<Campus> findAllByInstitutionIdAndDeletedAtIsNull(UUID institutionId);

    Optional<Campus> findByIdAndDeletedAtIsNull(UUID id);
}
