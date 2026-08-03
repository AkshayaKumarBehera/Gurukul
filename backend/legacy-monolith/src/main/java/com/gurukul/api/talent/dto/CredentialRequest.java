package com.gurukul.api.talent.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDate;

public record CredentialRequest(
        @NotBlank(message = "Credential type is required") String credentialType,
        String issuingBody,
        String credentialNumber,
        LocalDate issuedOn,
        LocalDate expiresOn) {
}
