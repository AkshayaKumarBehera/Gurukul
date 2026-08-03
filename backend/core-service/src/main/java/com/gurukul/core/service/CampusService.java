package com.gurukul.core.service;

import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.core.dto.CampusResponse;
import com.gurukul.core.repository.CampusRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CampusService {

    private final CampusRepository campusRepository;

    public CampusResponse get(UUID id) {
        return campusRepository.findByIdAndDeletedAtIsNull(id)
                .map(CampusResponse::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Campus", id));
    }
}
