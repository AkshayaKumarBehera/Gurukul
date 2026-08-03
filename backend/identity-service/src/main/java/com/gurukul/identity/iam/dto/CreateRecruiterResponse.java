package com.gurukul.identity.iam.dto;

/**
 * The temp password is returned exactly once, here, and never stored in
 * plaintext or logged — the institution admin is responsible for relaying it
 * to the recruiter until comms-service exists to email it directly.
 */
public record CreateRecruiterResponse(UserResponse user, String temporaryPassword) {
}
