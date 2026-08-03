package com.gurukul.api.talent.dto;

import jakarta.validation.constraints.NotBlank;

public record EducationRequest(
        @NotBlank(message = "Degree is required") String degree,
        String fieldOfStudy,
        @NotBlank(message = "Institution name is required") String institutionName,
        Short startYear,
        Short endYear,
        String grade,
        boolean isHighest) {
}
