package com.gurukul.hiring.service;

import com.gurukul.common.event.InterviewScheduled;
import com.gurukul.common.exception.BadRequestException;
import com.gurukul.common.exception.ResourceNotFoundException;
import com.gurukul.common.security.UserPrincipal;
import com.gurukul.hiring.dto.InterviewResponse;
import com.gurukul.hiring.dto.InterviewScheduleRequest;
import com.gurukul.hiring.dto.InterviewStatusUpdateRequest;
import com.gurukul.hiring.entity.Application;
import com.gurukul.hiring.entity.Interview;
import com.gurukul.hiring.entity.InterviewMode;
import com.gurukul.hiring.entity.InterviewStatus;
import com.gurukul.hiring.entity.InterviewStatusHistory;
import com.gurukul.hiring.entity.Requisition;
import com.gurukul.hiring.repository.ApplicationRepository;
import com.gurukul.hiring.repository.InterviewRepository;
import com.gurukul.hiring.repository.InterviewStatusHistoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class InterviewService {

    /** Same shape as {@link RequisitionStateMachine}/{@link ApplicationStateMachine} — a first-pass table, not sourced from any spec. */
    private static final java.util.Map<InterviewStatus, Set<InterviewStatus>> ALLOWED_TRANSITIONS = java.util.Map.of(
            InterviewStatus.SCHEDULED, EnumSet.of(InterviewStatus.COMPLETED, InterviewStatus.CANCELLED, InterviewStatus.RESCHEDULED),
            InterviewStatus.RESCHEDULED, EnumSet.of(InterviewStatus.COMPLETED, InterviewStatus.CANCELLED, InterviewStatus.RESCHEDULED),
            InterviewStatus.COMPLETED, EnumSet.noneOf(InterviewStatus.class),
            InterviewStatus.CANCELLED, EnumSet.noneOf(InterviewStatus.class));

    private final InterviewRepository interviewRepository;
    private final InterviewStatusHistoryRepository historyRepository;
    private final ApplicationRepository applicationRepository;
    private final HiringEventPublisher eventPublisher;

    public InterviewResponse schedule(UUID applicationId, UserPrincipal caller, InterviewScheduleRequest request) {
        Application application = findApplication(applicationId);
        Requisition requisition = application.getRequisition();
        assertManages(requisition, caller);
        validateModeFields(request);

        Interview interview = Interview.builder()
                .requisitionId(requisition.getId())
                .applicationId(applicationId)
                .scheduledAt(request.scheduledAt())
                .durationMinutes(request.durationMinutes())
                .mode(request.mode())
                .location(request.location())
                .meetingLink(request.meetingLink())
                .interviewerUserIds(request.interviewerUserIds() != null ? request.interviewerUserIds() : Set.of())
                .scheduledBy(caller.getId())
                .build();
        interview = interviewRepository.save(interview);
        recordHistory(interview.getId(), null, InterviewStatus.SCHEDULED, caller.getId(), null);
        publishScheduled(interview, application);

        return InterviewResponse.from(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> listByApplication(UUID applicationId) {
        return interviewRepository.findAllByApplicationIdAndDeletedAtIsNullOrderByScheduledAtAsc(applicationId)
                .stream().map(InterviewResponse::from).toList();
    }

    public InterviewResponse reschedule(UUID id, UserPrincipal caller, InterviewScheduleRequest request) {
        Interview interview = findEntity(id);
        Application application = findApplication(interview.getApplicationId());
        assertManages(application.getRequisition(), caller);
        validateModeFields(request);

        InterviewStatus previous = interview.getStatus();
        validateTransition(previous, InterviewStatus.RESCHEDULED);

        interview.setScheduledAt(request.scheduledAt());
        interview.setDurationMinutes(request.durationMinutes());
        interview.setMode(request.mode());
        interview.setLocation(request.location());
        interview.setMeetingLink(request.meetingLink());
        interview.setInterviewerUserIds(request.interviewerUserIds() != null ? request.interviewerUserIds() : Set.of());
        interview.setStatus(InterviewStatus.RESCHEDULED);
        interviewRepository.save(interview);
        recordHistory(id, previous, InterviewStatus.RESCHEDULED, caller.getId(), "Rescheduled");
        publishScheduled(interview, application);

        return InterviewResponse.from(interview);
    }

    public InterviewResponse updateStatus(UUID id, UserPrincipal caller, InterviewStatusUpdateRequest request) {
        Interview interview = findEntity(id);
        Application application = findApplication(interview.getApplicationId());
        assertManages(application.getRequisition(), caller);

        InterviewStatus previous = interview.getStatus();
        validateTransition(previous, request.status());

        interview.setStatus(request.status());
        if (request.status() == InterviewStatus.COMPLETED && request.feedback() != null) {
            interview.setFeedback(request.feedback());
        }
        interviewRepository.save(interview);
        recordHistory(id, previous, request.status(), caller.getId(), request.note());

        return InterviewResponse.from(interview);
    }

    private Interview findEntity(UUID id) {
        return interviewRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Interview", id));
    }

    private Application findApplication(UUID applicationId) {
        return applicationRepository.findByIdAndDeletedAtIsNull(applicationId)
                .orElseThrow(() -> ResourceNotFoundException.of("Application", applicationId));
    }

    private void validateModeFields(InterviewScheduleRequest request) {
        if (request.mode() == InterviewMode.ONSITE && (request.location() == null || request.location().isBlank())) {
            throw new BadRequestException("location is required when mode is ONSITE");
        }
        if (request.mode() == InterviewMode.VIDEO && (request.meetingLink() == null || request.meetingLink().isBlank())) {
            throw new BadRequestException("meetingLink is required when mode is VIDEO");
        }
    }

    private void validateTransition(InterviewStatus from, InterviewStatus to) {
        if (from == to) {
            throw new BadRequestException("Interview is already " + to);
        }
        if (!ALLOWED_TRANSITIONS.get(from).contains(to)) {
            throw new BadRequestException("Cannot move an interview from " + from + " to " + to);
        }
    }

    /** Same institution-scoping rule as {@code ApplicationService.assertManages} — RECRUITER carries an institutionId too, so this needs no role-specific branch. */
    private void assertManages(Requisition requisition, UserPrincipal caller) {
        if (caller.hasRole("PLATFORM_OPS")) {
            return;
        }
        if (caller.getInstitutionId() == null || !caller.getInstitutionId().equals(requisition.getInstitutionId())) {
            throw new AccessDeniedException("You do not administer the institution behind this requisition");
        }
    }

    private void recordHistory(UUID interviewId, InterviewStatus from, InterviewStatus to, UUID actorUserId, String note) {
        historyRepository.save(InterviewStatusHistory.builder()
                .interviewId(interviewId)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorUserId)
                .note(note)
                .build());
    }

    private void publishScheduled(Interview interview, Application application) {
        eventPublisher.publishInterviewScheduled(new InterviewScheduled(
                interview.getId(),
                interview.getApplicationId(),
                interview.getRequisitionId(),
                application.getCandidateUserId(),
                List.copyOf(interview.getInterviewerUserIds()),
                interview.getScheduledAt(),
                interview.getMode().name(),
                interview.getLocation(),
                interview.getMeetingLink()));
    }
}
