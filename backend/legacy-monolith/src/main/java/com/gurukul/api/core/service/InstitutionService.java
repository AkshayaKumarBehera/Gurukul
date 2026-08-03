package com.gurukul.api.core.service;

import com.gurukul.api.common.exception.ResourceNotFoundException;
import com.gurukul.api.core.dto.InstitutionRequest;
import com.gurukul.api.core.dto.InstitutionResponse;
import com.gurukul.api.core.entity.Institution;
import com.gurukul.api.core.repository.InstitutionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InstitutionService {

    private final InstitutionRepository institutionRepository;

    public Page<InstitutionResponse> list(Pageable pageable) {
        return institutionRepository.findAllByDeletedAtIsNull(pageable).map(InstitutionResponse::from);
    }

    public InstitutionResponse get(UUID id) {
        return institutionRepository.findByIdAndDeletedAtIsNull(id)
                .map(InstitutionResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Institution", id));
    }

    @Transactional
    public InstitutionResponse create(InstitutionRequest request) {
        Institution institution = Institution.builder()
                .legalName(request.legalName())
                .displayName(request.displayName())
                .institutionType(request.institutionType())
                .websiteUrl(request.websiteUrl())
                .build();
        return InstitutionResponse.from(institutionRepository.save(institution));
    }

    /** For other modules (e.g. Hiring) that need the entity itself, not just the response DTO. */
    public Institution findEntity(UUID id) {
        return institutionRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Institution", id));
    }
}
