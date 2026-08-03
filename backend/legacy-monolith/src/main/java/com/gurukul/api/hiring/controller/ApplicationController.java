package com.gurukul.api.hiring.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.common.dto.PageResponse;
import com.gurukul.api.hiring.dto.ApplicationResponse;
import com.gurukul.api.hiring.dto.ApplicationStatusUpdateRequest;
import com.gurukul.api.hiring.dto.ApplyRequest;
import com.gurukul.api.hiring.service.ApplicationService;
import com.gurukul.api.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Applications", description = "The ATS pipeline — apply, track status, review")
public class ApplicationController {

    private final ApplicationService applicationService;

    @PostMapping("/jobs/{requisitionId}/apply")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "Apply to a requisition", description = "Enforces BR-02 (one active application per candidate per requisition).")
    public ApiResponse<ApplicationResponse> apply(
            @PathVariable UUID requisitionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ApplyRequest request) {
        return ApiResponse.of(applicationService.apply(principal.getId(), requisitionId, request), "Application submitted");
    }

    @GetMapping("/applications")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "List my applications")
    public ApiResponse<PageResponse<ApplicationResponse>> listMine(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(applicationService.listMine(principal.getId(), pageable)));
    }

    @GetMapping("/applications/{id}")
    @Operation(summary = "Get an application by id")
    public ApiResponse<ApplicationResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(applicationService.get(id));
    }

    @GetMapping("/requisitions/{requisitionId}/applications")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
    @Operation(summary = "List applicants to a requisition", description = "The Employer Dashboard's ATS pipeline view. Scoped to the caller's own institution unless PLATFORM_OPS.")
    public ApiResponse<PageResponse<ApplicationResponse>> listByRequisition(
            @PathVariable UUID requisitionId, @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(applicationService.listByRequisition(requisitionId, principal, pageable)));
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
    @Operation(summary = "Move an application to a new pipeline stage", description = "Logs to application_stage_history and emits application.status-changed to Kafka. institutionId scoping: only the requisition's own institution admin (or PLATFORM_OPS) may act.")
    public ApiResponse<ApplicationResponse> updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ApplicationStatusUpdateRequest request) {
        return ApiResponse.of(applicationService.updateStatus(id, principal, request), "Status updated");
    }
}
