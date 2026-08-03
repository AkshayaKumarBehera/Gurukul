package com.gurukul.talent.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Body for hiring-service's internal get-or-create call. Unlike the
 * {@code /api/v1/profile/**} paths (which trust a validated {@code UserPrincipal}),
 * these fields are caller-asserted — hiring-service already validated the
 * candidate's own JWT itself and is relaying its claims here, since talent-service
 * has no way to independently re-verify a token that was never sent to it.
 */
public record GetOrCreateCandidateProfileRequest(
        @NotNull(message = "userId is required") UUID userId,
        @NotBlank(message = "fullName is required") String fullName,
        @NotBlank(message = "email is required") String email) {
}
