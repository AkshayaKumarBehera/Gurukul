package com.gurukul.api.hiring.dto;

import com.gurukul.api.hiring.entity.JobTitle;

import java.util.UUID;

public record JobTitleResponse(UUID id, String code, String name, String roleCategory, String defaultEligibilityBody) {

    public static JobTitleResponse from(JobTitle jt) {
        return new JobTitleResponse(
                jt.getId(),
                jt.getCode(),
                jt.getName(),
                jt.getRoleCategory().name(),
                jt.getDefaultEligibilityBody() != null ? jt.getDefaultEligibilityBody().name() : null);
    }
}
