package com.gurukul.api.hiring.entity;

import com.gurukul.api.common.entity.BaseEntity;
import com.gurukul.api.core.entity.Campus;
import com.gurukul.api.core.entity.Institution;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;

/** Mirrors {@code hiring.requisitions} from the Database Design (Prompt 3). */
@Getter
@Setter
@Entity
@Table(name = "requisitions", schema = "hiring")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Requisition extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "institution_id", nullable = false)
    private Institution institution;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campus_id")
    private Campus campus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "job_title_id", nullable = false)
    private JobTitle jobTitle;

    @Enumerated(EnumType.STRING)
    @Column(name = "engagement_type", nullable = false)
    private EngagementType engagementType;

    private String subject;

    @Enumerated(EnumType.STRING)
    @Column(name = "eligibility_body")
    @lombok.Builder.Default
    private EligibilityBody eligibilityBody = EligibilityBody.NONE;

    @Column(name = "min_qualification")
    private String minQualification;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "vacancies_count", nullable = false)
    @lombok.Builder.Default
    private int vacanciesCount = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @lombok.Builder.Default
    private RequisitionStatus status = RequisitionStatus.DRAFT;

    /** BR-04: a teaching-role requisition may not go live with this false — enforced in the service layer. */
    @Column(name = "requires_verification", nullable = false)
    @lombok.Builder.Default
    private boolean requiresVerification = true;

    /**
     * A plain id, not a {@code @ManyToOne} to {@code iam.User} — {@code hiring}
     * has no business holding a live JPA relationship into another module's
     * data (part of the identity-service extraction). Nothing here
     * reads back a creator's name/email, so there's nothing to denormalize;
     * if that ever changes, add the display fields the same way
     * {@code RequisitionResponse} already denormalizes institution fields.
     */
    @Column(name = "created_by", nullable = false)
    private UUID createdByUserId;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "closed_at")
    private Instant closedAt;
}
