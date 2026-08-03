package com.gurukul.api.iam.entity;

import com.gurukul.api.common.entity.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.HashSet;
import java.util.Set;

/** Mirrors {@code iam.users} from the Database Design (Prompt 3). */
@Getter
@Setter
@Entity
@Table(name = "users", schema = "iam")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class User extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String email;

    /** Argon2id hash — never the plaintext, never logged. Nullable for OAuth2-only accounts. */
    @Column(name = "password_hash")
    private String passwordHash;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "mfa_enabled", nullable = false)
    @Builder.Default
    private boolean mfaEnabled = false;

    /** OAuth2 provider this account was created/linked through, if any (e.g. "google"). */
    @Column(name = "oauth_provider")
    private String oauthProvider;

    /**
     * Which institution this user administers — set at signup for
     * INSTITUTION_ADMIN accounts (see AuthService), null for CANDIDATE and
     * PLATFORM_OPS. Not a foreign-key relationship on purpose: this table is
     * in the {@code iam} schema and shouldn't take a hard JPA dependency on
     * {@code core.Institution} for a single scoping column — services that
     * need the full entity look it up via InstitutionService.
     */
    @Column(name = "institution_id")
    private java.util.UUID institutionId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_roles", schema = "iam", joinColumns = @jakarta.persistence.JoinColumn(name = "user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false)
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    public enum UserStatus {
        ACTIVE, SUSPENDED, PENDING_VERIFICATION
    }
}
