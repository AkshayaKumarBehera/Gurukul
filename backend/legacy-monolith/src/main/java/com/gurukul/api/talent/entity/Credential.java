package com.gurukul.api.talent.entity;

import com.gurukul.api.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;

/** Mirrors {@code talent.credentials} — a candidate's NET/SET/PhD/license claims, each independently verifiable. */
@Getter
@Setter
@Entity
@Table(name = "credentials", schema = "talent")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Credential extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_id", nullable = false)
    private CandidateProfile candidate;

    @Column(name = "credential_type", nullable = false)
    private String credentialType;

    @Column(name = "issuing_body")
    private String issuingBody;

    @Column(name = "credential_number")
    private String credentialNumber;

    @Column(name = "issued_on")
    private LocalDate issuedOn;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    @lombok.Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    public enum VerificationStatus { UNVERIFIED, PENDING, VERIFIED, FAILED }
}
