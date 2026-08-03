package com.gurukul.api.core.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.common.dto.PageResponse;
import com.gurukul.api.core.dto.InstitutionRequest;
import com.gurukul.api.core.dto.InstitutionResponse;
import com.gurukul.api.core.service.InstitutionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/institutions")
@RequiredArgsConstructor
@Tag(name = "Institutions", description = "Educational institutions on the platform")
public class InstitutionController {

    private final InstitutionService institutionService;

    @GetMapping
    @Operation(summary = "List institutions", description = "Public — powers the Company Profile / directory surfaces.")
    public ApiResponse<PageResponse<InstitutionResponse>> list(Pageable pageable) {
        return ApiResponse.of(PageResponse.from(institutionService.list(pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get institution by id")
    public ApiResponse<InstitutionResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(institutionService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PLATFORM_OPS')")
    @Operation(summary = "Onboard an institution", description = "Platform Ops only — mirrors the KYC gate (BR-01) from the PRD.")
    public ApiResponse<InstitutionResponse> create(@Valid @RequestBody InstitutionRequest request) {
        return ApiResponse.of(institutionService.create(request), "Institution created");
    }
}
