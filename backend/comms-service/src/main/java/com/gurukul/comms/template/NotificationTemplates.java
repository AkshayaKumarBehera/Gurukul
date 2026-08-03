package com.gurukul.comms.template;

import com.gurukul.common.event.ApplicationStatusChangedEvent;
import com.gurukul.common.event.DocumentVerificationCompleted;
import com.gurukul.common.event.InterviewScheduled;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Plain string-format templates, one subject/body pair per event type — no
 * templating engine, no template table in the DB. Kept to a sentence or two;
 * real HTML email design is a future polish pass, not this one.
 */
public final class NotificationTemplates {

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'UTC'").withZone(ZoneOffset.UTC);

    private NotificationTemplates() {
    }

    // -- ApplicationStatusChangedEvent ---------------------------------------
    // NOTE: this event only carries applicationId/requisitionId/candidateUserId/
    // fromStatus/toStatus/changedAt — no candidate name, email, or requisition
    // title. The body below is deliberately generic/dashboard-pointing rather
    // than inventing a cross-service enrichment call this event wasn't
    // designed to support (see ApplicationStatusChangedConsumer's Javadoc).

    public static String applicationStatusChangedSubject(ApplicationStatusChangedEvent event) {
        return "Your application status has changed";
    }

    public static String applicationStatusChangedBody(ApplicationStatusChangedEvent event) {
        return String.format(
                "Your application (ref %s) status changed from %s to %s. "
                        + "Log in to your dashboard for full details.",
                event.applicationId(), event.fromStatus(), event.toStatus());
    }

    // -- InterviewScheduled ---------------------------------------------------
    // This event carries enough (scheduledAt, mode, location, meetingLink) for
    // a real, specific notification body.

    public static String interviewScheduledSubject(InterviewScheduled event) {
        return "Your interview has been scheduled";
    }

    public static String interviewScheduledBody(InterviewScheduled event) {
        String when = TIMESTAMP_FORMAT.format(event.scheduledAt());
        String whereLine = event.meetingLink() != null && !event.meetingLink().isBlank()
                ? "Join link: " + event.meetingLink()
                : "Location: " + event.location();
        return String.format(
                "Your interview is scheduled for %s (mode: %s). %s",
                when, event.mode(), whereLine);
    }

    // -- DocumentVerificationCompleted -----------------------------------------

    public static String documentVerificationCompletedSubject(DocumentVerificationCompleted event) {
        return "APPROVED".equalsIgnoreCase(event.status())
                ? "Your document has been verified"
                : "Update on your document verification";
    }

    public static String documentVerificationCompletedBody(DocumentVerificationCompleted event) {
        if ("APPROVED".equalsIgnoreCase(event.status())) {
            return "Good news — your submitted document has been reviewed and verified.";
        }
        String reason = event.rejectionReason() != null && !event.rejectionReason().isBlank()
                ? event.rejectionReason()
                : "no reason provided";
        return String.format("Your submitted document was not approved. Reason: %s", reason);
    }
}
