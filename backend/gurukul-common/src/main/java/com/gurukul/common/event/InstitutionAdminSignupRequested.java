package com.gurukul.common.event;

import com.gurukul.common.enums.InstitutionType;

import java.time.Instant;
import java.util.UUID;

/**
 * Published by identity-service to {@code iam.institution-admin-signup-requested}
 * right after creating a {@code User} row for a new INSTITUTION_ADMIN signup.
 * The user already exists and has usable tokens by the time this is
 * published — this is the start of an eventually-consistent saga, not a
 * blocking precondition of signup succeeding.
 *
 * <p>Consumed by core-service, which creates the {@code Institution} and
 * replies with {@link InstitutionLinkedToAdmin}.
 */
public record InstitutionAdminSignupRequested(
        UUID userId,
        String institutionName,
        InstitutionType institutionType,
        Instant requestedAt) {
}
