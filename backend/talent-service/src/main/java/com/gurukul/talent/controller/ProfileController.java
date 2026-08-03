package com.gurukul.talent.controller;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.talent.dto.CredentialRequest;
import com.gurukul.talent.dto.DocumentResponse;
import com.gurukul.talent.dto.EducationRequest;
import com.gurukul.talent.dto.ProfileResponse;
import com.gurukul.talent.dto.ProfileUpdateRequest;
import com.gurukul.talent.entity.DocumentType;
import com.gurukul.talent.service.CandidateProfileService;
import com.gurukul.talent.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/profile")
@RequiredArgsConstructor
@PreAuthorize("hasRole('CANDIDATE')")
@Tag(name = "Candidate Profile", description = "The authenticated candidate's own profile")
public class ProfileController {

    private final CandidateProfileService candidateProfileService;
    private final DocumentService documentService;

    @GetMapping("/me")
    @Operation(summary = "Get my profile")
    public ApiResponse<ProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.of(candidateProfileService.getMyProfile(principal));
    }

    @PutMapping("/me")
    @Operation(summary = "Update my profile")
    public ApiResponse<ProfileResponse> updateMe(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody ProfileUpdateRequest request) {
        return ApiResponse.of(candidateProfileService.updateMyProfile(principal, request), "Profile updated");
    }

    @PostMapping("/me/education")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add an education record")
    public ApiResponse<ProfileResponse> addEducation(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody EducationRequest request) {
        return ApiResponse.of(candidateProfileService.addEducation(principal, request), "Education added");
    }

    @PostMapping("/me/credentials")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a credential")
    public ApiResponse<ProfileResponse> addCredential(
            @AuthenticationPrincipal UserPrincipal principal, @Valid @RequestBody CredentialRequest request) {
        return ApiResponse.of(candidateProfileService.addCredential(principal, request), "Credential added");
    }

    @PostMapping(value = "/me/documents", consumes = "multipart/form-data")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a document (resume, degree certificate, ID proof, ...)")
    public ApiResponse<DocumentResponse> uploadDocument(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam DocumentType documentType,
            @RequestParam MultipartFile file) {
        return ApiResponse.of(documentService.upload(principal, documentType, file), "Document uploaded");
    }
}
