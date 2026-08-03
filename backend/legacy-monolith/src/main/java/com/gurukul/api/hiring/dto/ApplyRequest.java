package com.gurukul.api.hiring.dto;

import jakarta.validation.constraints.Size;

public record ApplyRequest(
        @Size(max = 4000, message = "Cover note must be under 4000 characters") String coverNote) {
}
