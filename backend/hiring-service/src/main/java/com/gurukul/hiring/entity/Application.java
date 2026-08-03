package com.gurukul.hiring.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Mirrors {@code hiring.applications} from the Database Design (Prompt 3).
 * BR-02 ("one active application per candidate per requisition") is
 * deliberately <em>not</em> a blanket {@code @UniqueConstraint} here — that
 * would permanently block re-application after a rejection. It's enforced
 * instead as a partial unique index in the Flyway migration
 * ({@code WHERE status NOT IN ('REJECTED','WITHDRAWN')}), backed by a
 * service-layer check for a friendly error message before the DB ever sees
 * a conflicting insert.
 *
 * <p>{@code candidateProfileId} used to be a live {@code @ManyToOne} to
 * {@code CandidateProfile} — now that talent-service owns that data in its
 * own database, this holds only the plain id (talent-service's own
 * candidate-profile primary key) plus a denormalized snapshot
 * ({@code candidateUserId}/{@code candidateName}) populated by
 * {@code TalentServiceClient.getOrCreateCandidateProfile()} at apply() time.
 */
@Getter
@Setter
@Entity
@Table(name = "applications", schema = "hiring")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Application extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requisition_id", nullable = false)
    private Requisition requisition;

    @Column(name = "candidate_id", nullable = false)
    private UUID candidateProfileId;

    @Column(name = "candidate_user_id", nullable = false)
    private UUID candidateUserId;

    @Column(name = "candidate_name", nullable = false)
    private String candidateName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @lombok.Builder.Default
    private ApplicationStatus status = ApplicationStatus.APPLIED;

    @Column(name = "match_score", precision = 5, scale = 2)
    private BigDecimal matchScore;

    @Column(name = "cover_note", columnDefinition = "text")
    private String coverNote;
}
