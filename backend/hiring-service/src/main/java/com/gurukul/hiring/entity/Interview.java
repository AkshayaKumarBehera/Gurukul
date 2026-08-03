package com.gurukul.hiring.entity;

import com.gurukul.common.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Interviewer ids are a plain {@code @ElementCollection}, not a Postgres
 * array column — no array-typed column exists anywhere else in this schema,
 * and each id points at identity-service's User, so (as with every other
 * cross-service reference here) it's a plain UUID, not a foreign key.
 */
@Getter
@Setter
@Entity
@Table(name = "interviews", schema = "hiring")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Interview extends BaseEntity {

    @Column(name = "requisition_id", nullable = false)
    private UUID requisitionId;

    @Column(name = "application_id", nullable = false)
    private UUID applicationId;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InterviewMode mode;

    /** Physical address for ONSITE — null for VIDEO/PHONE. */
    private String location;

    /** Video-call link for VIDEO — null for ONSITE/PHONE. */
    @Column(name = "meeting_link")
    private String meetingLink;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    @Column(columnDefinition = "text")
    private String feedback;

    @Column(name = "scheduled_by", nullable = false)
    private UUID scheduledBy;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "interview_interviewers", schema = "hiring",
            joinColumns = @JoinColumn(name = "interview_id"))
    @Column(name = "user_id", nullable = false)
    @Builder.Default
    private Set<UUID> interviewerUserIds = new HashSet<>();
}
