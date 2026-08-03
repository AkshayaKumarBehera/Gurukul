package com.gurukul.api.hiring.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.common.dto.PageResponse;
import com.gurukul.api.hiring.dto.RequisitionRequest;
import com.gurukul.api.hiring.dto.RequisitionResponse;
import com.gurukul.api.hiring.service.RequisitionService;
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
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'PLATFORM_OPS')")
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
}
