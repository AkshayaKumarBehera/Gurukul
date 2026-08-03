package com.gurukul.api.search.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.common.dto.PageResponse;
import com.gurukul.api.search.document.JobDocument;
import com.gurukul.api.search.service.JobSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/search")
@RequiredArgsConstructor
@Tag(name = "Search", description = "Elasticsearch-backed job search — the Search Jobs surface")
public class SearchController {

    private final JobSearchService jobSearchService;

    @GetMapping("/jobs")
    @Operation(summary = "Full-text search across published jobs", description = "Public. Multi-match across title, subject, and institution name.")
    public ApiResponse<PageResponse<JobDocument>> search(
            @RequestParam(required = false) String q, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(jobSearchService.search(q, pageable)));
    }
}
