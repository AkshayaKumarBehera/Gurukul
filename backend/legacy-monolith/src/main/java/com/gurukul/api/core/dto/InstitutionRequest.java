package com.gurukul.api.core.dto;

import com.gurukul.api.core.entity.InstitutionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record InstitutionRequest(
        @NotBlank(message = "Legal name is required") String legalName,
        @NotBlank(message = "Display name is required") String displayName,
        @NotNull(message = "Institution type is required") InstitutionType institutionType,
        String websiteUrl) {
}
