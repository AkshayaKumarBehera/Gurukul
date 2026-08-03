package com.gurukul.search.service;

import com.gurukul.search.document.JobDocument;
import com.gurukul.search.repository.JobSearchRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobSearchServiceTest {

    @Mock
    private JobSearchRepository jobSearchRepository;

    private JobSearchService jobSearchService;

    @Test
    void blankQueryDelegatesToFindAll() {
        jobSearchService = new JobSearchService(jobSearchRepository);
        Pageable pageable = Pageable.unpaged();
        Page<JobDocument> page = new PageImpl<>(java.util.List.of());
        when(jobSearchRepository.findAll(pageable)).thenReturn(page);

        Page<JobDocument> result = jobSearchService.search("  ", pageable);

        assertThat(result).isSameAs(page);
        verify(jobSearchRepository).findAll(pageable);
        verify(jobSearchRepository, never()).searchByKeyword(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void nonBlankQueryDelegatesToSearchByKeyword() {
        jobSearchService = new JobSearchService(jobSearchRepository);
        Pageable pageable = Pageable.unpaged();
        Page<JobDocument> page = new PageImpl<>(java.util.List.of());
        when(jobSearchRepository.searchByKeyword("physics teacher", pageable)).thenReturn(page);

        Page<JobDocument> result = jobSearchService.search("physics teacher", pageable);

        assertThat(result).isSameAs(page);
        verify(jobSearchRepository).searchByKeyword("physics teacher", pageable);
        verify(jobSearchRepository, never()).findAll(pageable);
    }
}
