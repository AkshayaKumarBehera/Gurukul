package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.InterviewMode;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Used both to schedule a new interview and to reschedule an existing one — same fields either way. */
public record InterviewScheduleRequest(
        @NotNull(message = "scheduledAt is required")
        @Future(message = "scheduledAt must be in the future")
        Instant scheduledAt,

        @Positive(message = "durationMinutes must be positive")
        int durationMinutes,

        @NotNull(message = "mode is required") InterviewMode mode,

        /** Required when mode == ONSITE. */
        String location,

        /** Required when mode == VIDEO. */
        String meetingLink,

        Set<UUID> interviewerUserIds) {
}
