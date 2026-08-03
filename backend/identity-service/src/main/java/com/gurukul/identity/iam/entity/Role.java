package com.gurukul.identity.iam.entity;

/**
 * Simplified RBAC for this pass: a fixed role enum rather than the full
 * roles/permissions/role_permissions matrix from the Database Design
 * (Prompt 3). Sufficient for Spring Security's GrantedAuthority model;
 * the full permission-matrix tables are a follow-up if fine-grained,
 * per-institution permission overrides are needed later.
 */
public enum Role {
    CANDIDATE,
    INSTITUTION_ADMIN,
    RECRUITER,
    PLATFORM_OPS
}
