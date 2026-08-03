package com.gurukul.hiring.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.dto.PageResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.AssignRecruiterRequest;
import com.gurukul.hiring.dto.RequisitionRequest;
import com.gurukul.hiring.dto.RequisitionResponse;
import com.gurukul.hiring.dto.RequisitionStatusUpdateRequest;
import com.gurukul.hiring.service.RequisitionService;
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
@Tag(name = "Requisitions", description = "Job postings — the Search Jobs / Job Details / Employer Dashboard surfaces")
public class RequisitionController {

    private final RequisitionService requisitionService;

    @GetMapping("/jobs")
    @Operation(summary = "List published requisitions", description = "Public. Cached in Redis for 2 minutes.")
    public ApiResponse<PageResponse<RequisitionResponse>> listPublished(Pageable pageable) {
        return ApiResponse.of(requisitionService.listPublished(pageable));
    }

    @GetMapping("/jobs/{id}")
    @Operation(summary = "Get a requisition by id")
    public ApiResponse<RequisitionResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(requisitionService.get(id));
    }

    @GetMapping("/institutions/{institutionId}/requisitions")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "List an institution's own requisitions", description = "Every status, not just published — the Employer Dashboard's view. Scoped to the caller's own institution unless PLATFORM_OPS.")
    public ApiResponse<PageResponse<RequisitionResponse>> listByInstitution(
            @PathVariable UUID institutionId, @AuthenticationPrincipal UserPrincipal principal, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(requisitionService.listByInstitution(institutionId, principal, pageable)));
    }

    @PostMapping("/institutions/{institutionId}/requisitions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INSTITUTION_ADMIN')")
    @Operation(summary = "Create a draft requisition", description = "institutionId must match the caller's own institution.")
    public ApiResponse<RequisitionResponse> create(
            @PathVariable UUID institutionId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RequisitionRequest request) {
        return ApiResponse.of(requisitionService.create(institutionId, principal, request), "Requisition created");
    }

    @PatchMapping("/requisitions/{id}/publish")
    @PreAuthorize("hasRole('INSTITUTION_ADMIN')")
    @Operation(summary = "Publish a requisition", description = "Enforces BR-04 (mandatory verification for teaching roles) and emits requisition.published to Kafka.")
    public ApiResponse<RequisitionResponse> publish(
            @PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.of(requisitionService.publish(id, principal), "Requisition published");
    }

    @PatchMapping("/requisitions/{id}/status")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Move a requisition to a new status", description = "Every transition except -> PUBLISHED (use the dedicated /publish endpoint for that). Validated against the requisition state machine.")
    public ApiResponse<RequisitionResponse> updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RequisitionStatusUpdateRequest request) {
        return ApiResponse.of(requisitionService.updateStatus(id, principal, request.status()), "Status updated");
    }

    @PatchMapping("/requisitions/{id}/assign-recruiter")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
    @Operation(summary = "Assign or reassign the recruiter who owns this requisition's pipeline")
    public ApiResponse<RequisitionResponse> assignRecruiter(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AssignRecruiterRequest request) {
        return ApiResponse.of(requisitionService.assignRecruiter(id, principal, request), "Recruiter assigned");
    }
}
