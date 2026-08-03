package com.gurukul.api.hiring.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.hiring.dto.JobTitleResponse;
import com.gurukul.api.hiring.repository.JobTitleRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/job-titles")
@RequiredArgsConstructor
@Tag(name = "Job Titles", description = "Reference taxonomy (seeded from the PRD) used when creating a requisition")
public class JobTitleController {

    private final JobTitleRepository jobTitleRepository;

    @GetMapping
    @Operation(summary = "List all job titles")
    public ApiResponse<List<JobTitleResponse>> list() {
        return ApiResponse.of(jobTitleRepository.findAll().stream().map(JobTitleResponse::from).toList());
    }
}
