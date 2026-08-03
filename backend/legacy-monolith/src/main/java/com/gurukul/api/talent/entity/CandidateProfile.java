package com.gurukul.api.talent.entity;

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

import java.math.BigDecimal;
import java.util.UUID;

/** Mirrors {@code talent.candidate_profiles} from the Database Design (Prompt 3). */
@Getter
@Setter
@Entity
@Table(name = "candidate_profiles", schema = "talent")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class CandidateProfile extends BaseEntity {

    /**
     * A plain id, not a {@code @OneToOne} to {@code iam.User} — part of
     * the identity-service extraction. {@code fullName}/
     * {@code email} below are denormalized from the {@code User} row at
     * creation time (the one remaining seam — see
     * {@code CandidateProfileService.createProfile}) so every read here
     * stays within the {@code talent} schema.
     */
    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(nullable = false)
    private String email;

    private String headline;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(name = "current_location")
    private String currentLocation;

    @Column(name = "notice_period_days")
    private Integer noticePeriodDays;

    @Column(name = "expected_salary_min")
    private BigDecimal expectedSalaryMin;

    @Column(name = "expected_salary_max")
    private BigDecimal expectedSalaryMax;

    @Enumerated(EnumType.STRING)
    @Column(name = "profile_visibility", nullable = false)
    @lombok.Builder.Default
    private ProfileVisibility profileVisibility = ProfileVisibility.VISIBLE_TO_APPLIED;

    public enum ProfileVisibility { PUBLIC, VISIBLE_TO_APPLIED, PRIVATE }
}
