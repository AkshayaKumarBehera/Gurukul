package com.gurukul.core.entity;

import com.gurukul.common.entity.BaseEntity;
import com.gurukul.common.enums.InstitutionType;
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

/** Mirrors {@code core.institutions} from the Database Design (Prompt 3). */
@Getter
@Setter
@Entity
@Table(name = "institutions", schema = "core")
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
public class Institution extends BaseEntity {

    @Column(name = "legal_name", nullable = false)
    private String legalName;

    @Column(name = "display_name", nullable = false)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(name = "institution_type", nullable = false)
    private InstitutionType institutionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "kyc_status", nullable = false)
    @lombok.Builder.Default
    private KycStatus kycStatus = KycStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", nullable = false)
    @lombok.Builder.Default
    private VerificationStatus verificationStatus = VerificationStatus.UNVERIFIED;

    @Column(name = "website_url")
    private String websiteUrl;

    public enum KycStatus { PENDING, APPROVED, REJECTED }

    public enum VerificationStatus { UNVERIFIED, VERIFIED, SUSPENDED }
}
