package com.gurukul.hiring.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.InterviewResponse;
import com.gurukul.hiring.dto.InterviewScheduleRequest;
import com.gurukul.hiring.dto.InterviewStatusUpdateRequest;
import com.gurukul.hiring.service.InterviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Interviews", description = "Interview scheduling — part of the ATS pipeline")
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/applications/{applicationId}/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Schedule an interview for an application")
    public ApiResponse<InterviewResponse> schedule(
            @PathVariable UUID applicationId,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InterviewScheduleRequest request) {
        return ApiResponse.of(interviewService.schedule(applicationId, principal, request), "Interview scheduled");
    }

    @GetMapping("/applications/{applicationId}/interviews")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "List interviews scheduled for an application")
    public ApiResponse<List<InterviewResponse>> listByApplication(@PathVariable UUID applicationId) {
        return ApiResponse.of(interviewService.listByApplication(applicationId));
    }

    @PatchMapping("/interviews/{id}")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Reschedule an interview", description = "Moves the interview to RESCHEDULED and re-emits interview.scheduled.")
    public ApiResponse<InterviewResponse> reschedule(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InterviewScheduleRequest request) {
        return ApiResponse.of(interviewService.reschedule(id, principal, request), "Interview rescheduled");
    }

    @PatchMapping("/interviews/{id}/status")
    @PreAuthorize("hasAnyRole('INSTITUTION_ADMIN', 'RECRUITER', 'PLATFORM_OPS')")
    @Operation(summary = "Move an interview to a new status", description = "COMPLETED/CANCELLED are terminal; feedback is recorded when completing.")
    public ApiResponse<InterviewResponse> updateStatus(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InterviewStatusUpdateRequest request) {
        return ApiResponse.of(interviewService.updateStatus(id, principal, request), "Status updated");
    }
}
