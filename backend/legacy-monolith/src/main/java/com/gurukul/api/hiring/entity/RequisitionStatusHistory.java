package com.gurukul.api.hiring.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/** History table (Prompt 3): every status transition a requisition goes through — distinct from a generic audit log. */
@Getter
@Setter
@Entity
@Table(name = "requisition_status_history", schema = "hiring")
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RequisitionStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "requisition_id", nullable = false)
    private UUID requisitionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status")
    private RequisitionStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", nullable = false)
    private RequisitionStatus toStatus;

    @Column(name = "changed_by")
    private UUID changedBy;

    @Column(name = "changed_at", nullable = false)
    @Builder.Default
    private Instant changedAt = Instant.now();
}
