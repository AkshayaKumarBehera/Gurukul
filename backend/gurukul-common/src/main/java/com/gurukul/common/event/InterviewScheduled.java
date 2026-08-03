package com.gurukul.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Published to {@code hiring.interview-scheduled} by hiring-service on
 * interview create/reschedule. Consumed by comms-service to notify the
 * candidate (and, in a later pass, the interviewers).
 */
public record InterviewScheduled(
        UUID interviewId,
        UUID applicationId,
        UUID requisitionId,
        UUID candidateUserId,
        List<UUID> interviewerUserIds,
        Instant scheduledAt,
        String mode,
        String location,
        String meetingLink) {
}
