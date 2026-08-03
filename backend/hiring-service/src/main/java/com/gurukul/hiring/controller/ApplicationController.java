package com.gurukul.hiring.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.dto.PageResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.ApplicationResponse;
import com.gurukul.hiring.dto.ApplicationStatusUpdateRequest;
import com.gurukul.hiring.dto.ApplyRequest;
import com.gurukul.hiring.dto.BulkApplicationStatusUpdateRequest;
import com.gurukul.hiring.dto.BulkStatusUpdateResponse;
import com.gurukul.hiring.service.ApplicationService;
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
        return ApiResponse.of(applicationService.apply(principal, requisitionId, request), "Application submitted");
    }

    @GetMapping("/applications")
    @PreAuthorize("hasRole('CANDIDATE')")
    @Operation(summary = "List my applications")
    public ApiResponse<PageResponse<ApplicationResponse>> listMine(
            @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(applicationService.listMine(principal, pageable)));
    }

    @GetMapping("/applications/{id}")
    @Operation(summary = "Get an application by id")
    public ApiResponse<ApplicationResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(applicationService.get(id));
    }

    @GetMapping("/requisitions/{requisitionId}/applications")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "List applicants to a requisition", description = "The Employer Dashboard's ATS pipeline view. Scoped to the caller's own institution unless PLATFORM_OPS.")
    public ApiResponse<PageResponse<ApplicationResponse>> listByRequisition(
            @PathVariable UUID requisitionId, @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(applicationService.listByRequisition(requisitionId, principal, pageable)));
    }

    @PatchMapping("/applications/{id}/status")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Move an application to a new pipeline stage", description = "Validated against the application state machine. Logs to application_stage_history and emits application.status-changed to Kafka. institutionId scoping: only the requisition's own institution admin/recruiter (or PLATFORM_OPS) may act.")
    public ApiResponse<ApplicationResponse> updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ApplicationStatusUpdateRequest request) {
        return ApiResponse.of(applicationService.updateStatus(id, principal, request), "Status updated");
    }

    @PatchMapping("/applications/bulk-status")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Move multiple applications to a new pipeline stage in one call", description = "Partial success: each id is validated independently, so some may succeed while others fail (not found / illegal transition / access denied).")
    public ApiResponse<BulkStatusUpdateResponse> bulkUpdateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody BulkApplicationStatusUpdateRequest request) {
        return ApiResponse.of(applicationService.bulkUpdateStatus(principal, request), "Bulk status update complete");
    }
}
