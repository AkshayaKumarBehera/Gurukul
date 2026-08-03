package com.gurukul.talent.controller.internal;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.talent.dto.MatchingProfileResponse;
import com.gurukul.talent.service.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Never reachable from outside the internal network — the gateway must not route
 * {@code /internal/**}. The {@code InternalApiKeyFilter} (see SecurityConfig) is the
 * only gate here; no {@code @PreAuthorize} since no Spring Security {@code Authentication}
 * is ever set for this path.
 *
 * <p>Called by search-service's resume-matching pipeline — {@link MatchingProfileResponse}
 * is a frozen contract, see its Javadoc.
 */
@RestController
@RequestMapping("/internal/candidate-profiles")
@RequiredArgsConstructor
@Tag(name = "Internal - Matching Profile", description = "Called only by search-service's resume-matching pipeline")
public class MatchingProfileInternalController {

    private final DocumentService documentService;

    @GetMapping("/{id}/matching-profile")
    @Operation(summary = "Get a candidate's education/credentials/resume text for resume matching")
    public ApiResponse<MatchingProfileResponse> matchingProfile(@PathVariable UUID id) {
        return ApiResponse.of(documentService.getMatchingProfile(id));
    }
}
