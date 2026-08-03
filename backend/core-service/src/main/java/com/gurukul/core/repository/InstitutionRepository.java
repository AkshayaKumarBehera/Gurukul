package com.gurukul.core.repository;

import com.gurukul.core.entity.Institution;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InstitutionRepository extends JpaRepository<Institution, UUID> {

    Page<Institution> findAllByDeletedAtIsNull(Pageable pageable);

    Optional<Institution> findByIdAndDeletedAtIsNull(UUID id);
}
