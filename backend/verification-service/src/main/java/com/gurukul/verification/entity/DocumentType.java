package com.gurukul.verification.entity;

/**
 * Mirrors talent-service's own {@code DocumentType} enum values. Re-declared
 * here rather than shared — this service has no compile-time dependency on
 * talent-service's code, only on the Kafka event contract in gurukul-common.
 */
public enum DocumentType {
    RESUME,
    DEGREE_CERTIFICATE,
    ID_PROOF,
    OTHER
}
