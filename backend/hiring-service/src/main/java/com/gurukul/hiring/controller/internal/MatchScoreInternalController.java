package com.gurukul.hiring.controller.internal;

import com.gurukul.common.dto.ApiResponse;
import com.gurukul.hiring.dto.MatchScoreUpdateRequest;
import com.gurukul.hiring.service.ApplicationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Never reachable from outside the internal network — the gateway must not
 * route {@code /internal/**}. Gated by {@code InternalApiKeyFilter} only, same
 * as talent-service's get-or-create endpoint; no {@code @PreAuthorize}, since
 * no Spring Security {@code Authentication} is ever set on this path.
 *
 * <p>Called synchronously (not via Kafka) by search-service's resume-matching
 * pipeline — the caller needs a definite success/failure signal to decide
 * whether to retry, which a fire-and-forget event publish wouldn't give it.
 */
@RestController
@RequestMapping("/internal/applications")
@RequiredArgsConstructor
@Tag(name = "Internal - Applications", description = "Called only by search-service's resume-matching pipeline")
public class MatchScoreInternalController {

    private final ApplicationService applicationService;

    @PatchMapping("/{id}/match-score")
    @Operation(summary = "Set an application's hybrid rule+embedding match score")
    public ApiResponse<Void> updateMatchScore(
            @PathVariable UUID id, @Valid @RequestBody MatchScoreUpdateRequest request) {
        applicationService.updateMatchScore(id, request.matchScore());
        return ApiResponse.of(null, "Match score updated");
    }
}
