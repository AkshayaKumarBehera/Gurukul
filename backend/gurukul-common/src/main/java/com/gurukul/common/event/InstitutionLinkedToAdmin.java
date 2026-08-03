package com.gurukul.common.event;

import java.util.UUID;

/**
 * Published by core-service to {@code core.institution-linked-to-admin}
 * once it has created the {@code Institution} requested by an
 * {@link InstitutionAdminSignupRequested} event. identity-service consumes
 * this and sets {@code User.institutionId} — the completion of the
 * institution-admin signup saga.
 *
 * <p>Known, accepted gap: the access token issued at signup time (before
 * this event lands) won't carry an {@code institutionId} claim yet. Every
 * service reads it live from the JWT, but {@code GET /auth/me} always
 * reads live from identity-service's own database, so the very next call
 * after this event lands already reflects the link — only the first token
 * has the gap, and it's typically closed within milliseconds locally.
 */
public record InstitutionLinkedToAdmin(UUID userId, UUID institutionId) {
}
