package com.gurukul.verification.entity;

/** Lifecycle of a {@link VerificationRequest} — manual-assisted, so every terminal state is a human decision. */
public enum VerificationStatus {
    PENDING,
    IN_REVIEW,
    VERIFIED,
    REJECTED
}
