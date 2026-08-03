package com.gurukul.api.talent.controller;

import com.gurukul.api.common.dto.ApiResponse;
import com.gurukul.api.security.UserPrincipal;
import com.gurukul.api.talent.dto.CredentialRequest;
import com.gurukul.api.talent.dto.EducationRequest;
import com.gurukul.api.talent.dto.ProfileResponse;
import com.gurukul.api.talent.dto.ProfileUpdateRequest;
import com.gurukul.api.talent.service.CandidateProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
@Tag(name = "Candidate Profile", description = "The authenticated candidate's own profile")
public class ProfileController {

    private final CandidateProfileService candidateProfileService;

    @GetMapping("/me")
    @Operation(summary = "Get my profile")
    public ApiResponse<ProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.of(candidateProfileService.getMyProfile(principal.getId()));
    }

    @PutMapping("/me")
    @Operation(summary = "Update my profile")
    public ApiResponse<ProfileResponse> updateMe(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.of(candidateProfileService.updateMyProfile(principal.getId(), request), "Profile updated");
    }

    @PostMapping("/me/education")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add an education record")
    public ApiResponse<ProfileResponse> addEducation(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody EducationRequest request) {
        return ApiResponse.of(candidateProfileService.addEducation(principal.getId(), request), "Education added");
    }

    @PostMapping("/me/credentials")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a credential")
    public ApiResponse<ProfileResponse> addCredential(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CredentialRequest request) {
        return ApiResponse.of(candidateProfileService.addCredential(principal.getId(), request), "Credential added");
    }
}
