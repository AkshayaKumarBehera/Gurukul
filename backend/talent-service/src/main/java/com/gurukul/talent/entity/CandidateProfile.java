package com.gurukul.talent.entity;

import com.gurukul.common.entity.BaseEntity;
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
     * A plain id, not a {@code @OneToOne} to any {@code User} entity — talent-service
     * has no such entity and never will (identity-service owns it exclusively).
     * {@code fullName}/{@code email} below are denormalized at creation time, either
     * from the caller's own {@code UserPrincipal} (candidate's own request) or from
     * caller-asserted values (hiring-service's internal get-or-create call) — see
     * {@code CandidateProfileService.getOrCreate}.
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
