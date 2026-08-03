package com.gurukul.hiring.dto;

import com.gurukul.hiring.entity.Interview;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record InterviewResponse(
        UUID id,
        UUID requisitionId,
        UUID applicationId,
        Instant scheduledAt,
        int durationMinutes,
        String mode,
        String location,
        String meetingLink,
        String status,
        String feedback,
        Set<UUID> interviewerUserIds,
        UUID scheduledBy,
        Instant createdAt,
        Instant updatedAt) {

    public static InterviewResponse from(Interview i) {
        return new InterviewResponse(
                i.getId(),
                i.getRequisitionId(),
                i.getApplicationId(),
                i.getScheduledAt(),
                i.getDurationMinutes(),
                i.getMode().name(),
                i.getLocation(),
                i.getMeetingLink(),
                i.getStatus().name(),
                i.getFeedback(),
                i.getInterviewerUserIds(),
                i.getScheduledBy(),
                i.getCreatedAt(),
                i.getUpdatedAt());
    }
}
