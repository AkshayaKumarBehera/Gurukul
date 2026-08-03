package com.gurukul.api.core.dto;

import com.gurukul.api.core.entity.Institution;

import java.util.UUID;

public record InstitutionResponse(
        UUID id,
        String legalName,
        String displayName,
        String institutionType,
        String kycStatus,
        String verificationStatus,
        String websiteUrl) {

    public static InstitutionResponse from(Institution institution) {
        return new InstitutionResponse(
                institution.getId(),
                institution.getLegalName(),
                institution.getDisplayName(),
                institution.getInstitutionType().name(),
                institution.getKycStatus().name(),
                institution.getVerificationStatus().name(),
                institution.getWebsiteUrl());
    }
}
