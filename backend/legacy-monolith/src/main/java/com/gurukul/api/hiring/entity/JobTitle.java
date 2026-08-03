package com.gurukul.api.hiring.entity;

import com.gurukul.api.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** Mirrors {@code hiring.job_titles} — Professor … Guest Faculty, HR … Student Counselor (PRD, Prompt 1). */
@Getter
@Setter
@Entity
@Table(name = "job_titles", schema = "hiring")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class JobTitle extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_category", nullable = false)
    private RoleCategory roleCategory;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_eligibility_body")
    private EligibilityBody defaultEligibilityBody;
}
