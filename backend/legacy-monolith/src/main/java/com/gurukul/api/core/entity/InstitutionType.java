package com.gurukul.api.core.entity;

/** The 13 segments from the PRD (Prompt 1). A fixed enum here rather than the
 *  lookup table in the Database Design (Prompt 3), since the set doesn't
 *  change at runtime and an enum keeps the entity graph simpler for this pass. */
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
