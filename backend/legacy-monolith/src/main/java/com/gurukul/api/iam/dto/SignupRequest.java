package com.gurukul.api.iam.dto;

import com.gurukul.api.core.entity.InstitutionType;
import com.gurukul.api.iam.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150, message = "Full name must be between 2 and 150 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        String email,

        @NotBlank(message = "Password is required")
        @Size(min = 8, message = "Password must be at least 8 characters")
        String password,

        @NotNull(message = "Role is required")
        Role role,

        /** Required when {@code role == INSTITUTION_ADMIN}; ignored for CANDIDATE. A new
         *  Institution is created and linked to this account (AuthService) — there's no
         *  "join an existing institution" flow yet, so every admin signup starts one. */
        String institutionName,

        /** Required when {@code role == INSTITUTION_ADMIN}; ignored for CANDIDATE. */
        InstitutionType institutionType) {
}
