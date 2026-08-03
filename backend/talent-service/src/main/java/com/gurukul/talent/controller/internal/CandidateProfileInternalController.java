package com.gurukul.talent.controller.internal;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.talent.dto.CandidateProfileSummaryResponse;
import com.gurukul.talent.dto.GetOrCreateCandidateProfileRequest;
import com.gurukul.talent.service.CandidateProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Never reachable from outside the internal network — the gateway must not route
 * {@code /internal/**}. The {@code InternalApiKeyFilter} (see SecurityConfig) is the
 * only gate here; no {@code @PreAuthorize} since no Spring Security {@code Authentication}
 * is ever set for this path.
 */
@RestController
@RequestMapping("/internal/candidate-profiles")
@RequiredArgsConstructor
@Tag(name = "Internal - Candidate Profiles", description = "Called only by hiring-service during apply()")
public class CandidateProfileInternalController {

    private final CandidateProfileService candidateProfileService;

    @PostMapping("/get-or-create")
    @Operation(summary = "Get or create a candidate profile for the asserted candidate")
    public ApiResponse<CandidateProfileSummaryResponse> getOrCreate(
            @Valid @RequestBody GetOrCreateCandidateProfileRequest request) {
        return ApiResponse.of(candidateProfileService.getOrCreateForInternalCall(
                request.userId(), request.fullName(), request.email()));
    }
}
