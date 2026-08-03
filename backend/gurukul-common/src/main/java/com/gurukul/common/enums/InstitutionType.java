package com.gurukul.common.enums;

/**
 * The 13 segments from the PRD (Prompt 1). Lives in gurukul-common, not
 * core-service, because identity-service's signup DTO also needs it
 * (INSTITUTION_ADMIN signup collects institution type up front) — genuine
 * shared reference data, not core-service business logic leaking out.
 */
public enum InstitutionType {
    SCHOOL,
    COLLEGE,
    UNIVERSITY,
    ENGINEERING_COLLEGE,
    MEDICAL_COLLEGE,
    NURSING_COLLEGE,
    POLYTECHNIC,
    COACHING_INSTITUTE,
    INTERNATIONAL_SCHOOL,
    EDTECH_COMPANY,
    RESEARCH_INSTITUTE,
    NGO,
    TRAINING_CENTER
}
