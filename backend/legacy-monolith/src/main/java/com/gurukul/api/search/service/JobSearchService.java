package com.gurukul.api.search.service;

import com.gurukul.api.search.document.JobDocument;
import com.gurukul.api.search.repository.JobSearchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class JobSearchService {

    private final JobSearchRepository jobSearchRepository;

    public Page<JobDocument> search(String query, Pageable pageable) {
        if (query == null || query.isBlank()) {
            return jobSearchRepository.findAll(pageable);
        }
        return jobSearchRepository.searchByKeyword(query, pageable);
    }
}
