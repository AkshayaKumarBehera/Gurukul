package com.gurukul.identity.iam.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.identity.iam.dto.CreateRecruiterRequest;
import com.gurukul.identity.iam.dto.CreateRecruiterResponse;
import com.gurukul.identity.iam.service.RecruiterService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/institutions/me/recruiters")
@RequiredArgsConstructor
@Tag(name = "Recruiters", description = "Institution-admin-managed provisioning of RECRUITER accounts")
public class RecruiterController {

    private final RecruiterService recruiterService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INSTITUTION_ADMIN')")
    @Operation(summary = "Provision a RECRUITER account for the caller's own institution")
    public ApiResponse<CreateRecruiterResponse> createRecruiter(
            @AuthenticationPrincipal UserPrincipal caller,
            @Valid @RequestBody CreateRecruiterRequest request) {
        return ApiResponse.of(recruiterService.createRecruiter(caller, request), "Recruiter account created");
    }
}
