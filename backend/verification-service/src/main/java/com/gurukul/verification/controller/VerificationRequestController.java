package com.gurukul.verification.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.dto.PageResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.verification.dto.RejectVerificationRequest;
import com.gurukul.verification.dto.VerificationRequestResponse;
import com.gurukul.verification.entity.VerificationStatus;
import com.gurukul.verification.service.VerificationRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * The Admin Portal verification queue. Document verification is a
 * platform-wide trust concern, not an institution-specific one — a
 * candidate's degree certificate or ID proof is the same regardless of
 * which institution's job they're applying to, so every endpoint here is
 * PLATFORM_OPS-only. There is deliberately no INSTITUTION_ADMIN/RECRUITER
 * access at all, unlike hiring-service's institution-scoped endpoints.
 */
@RestController
@RequestMapping("/api/v1/verification-requests")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PLATFORM_OPS')")
@Tag(name = "Verification Requests", description = "Admin Portal — manual-assisted document verification queue")
public class VerificationRequestController {

    private final VerificationRequestService verificationRequestService;

    @GetMapping
    @Operation(summary = "List verification requests", description = "Optionally filtered by status.")
    public ApiResponse<PageResponse<VerificationRequestResponse>> list(
            @RequestParam(required = false) VerificationStatus status, Pageable pageable) {
        return ApiResponse.of(PageResponse.from(verificationRequestService.list(status, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a verification request by id")
    public ApiResponse<VerificationRequestResponse> get(@PathVariable UUID id) {
        return ApiResponse.of(verificationRequestService.get(id));
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a verification request", description = "Must be PENDING or IN_REVIEW. Emits verification.document-verification-completed.")
    public ApiResponse<VerificationRequestResponse> approve(
            @PathVariable UUID id, @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.of(verificationRequestService.approve(id, principal), "Verification request approved");
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a verification request", description = "Must be PENDING or IN_REVIEW. Emits verification.document-verification-completed.")
    public ApiResponse<VerificationRequestResponse> reject(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody RejectVerificationRequest request) {
        return ApiResponse.of(
                verificationRequestService.reject(id, principal, request.rejectionReason()), "Verification request rejected");
    }
}
