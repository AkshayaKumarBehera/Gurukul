package com.gurukul.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * Shared columns for every entity in every service: a UUID primary key,
 * audit timestamps, and the soft-delete convention from the Database Design
 * (Prompt 3) — rows are hidden via {@code deletedAt}, never hard-deleted.
 *
 * <p>{@code @SuperBuilder} here is required, not optional decoration — every
 * subclass entity's own {@code @SuperBuilder} depends on the parent
 * participating in the same builder chain; without it, Lombok has nothing
 * to generate {@code BaseEntityBuilder} from and every subclass fails to
 * compile.
 *
 * <p>Every service must enable {@code @EnableJpaAuditing} itself (was one
 * shared {@code JpaConfig} in the monolith; now each service owns its own
 * database, so each needs its own auditing config).
 */
@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseEntity {

    @Id
    @UuidGenerator
    @Column(updatable = false, nullable = false)
    private UUID id;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    @Column
    private Instant deletedAt;

    public boolean isDeleted() {
        return deletedAt != null;
    }
}
