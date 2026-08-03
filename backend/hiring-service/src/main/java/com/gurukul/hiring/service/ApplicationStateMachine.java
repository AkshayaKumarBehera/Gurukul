package com.gurukul.hiring.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.hiring.entity.ApplicationStatus;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.gurukul.hiring.entity.ApplicationStatus.APPLIED;
import static com.gurukul.hiring.entity.ApplicationStatus.HIRED;
import static com.gurukul.hiring.entity.ApplicationStatus.INTERVIEWING;
import static com.gurukul.hiring.entity.ApplicationStatus.OFFER;
import static com.gurukul.hiring.entity.ApplicationStatus.REJECTED;
import static com.gurukul.hiring.entity.ApplicationStatus.SCREENED;
import static com.gurukul.hiring.entity.ApplicationStatus.VERIFICATION;
import static com.gurukul.hiring.entity.ApplicationStatus.WITHDRAWN;

/**
 * Before this class existed, {@code updateStatus()} accepted any status to
 * any other status with zero validation. First-pass transition table, not
 * sourced from any spec — REJECTED/WITHDRAWN are reachable from every
 * non-terminal stage (a candidate or institution can end the pipeline at
 * any point), everything else only moves forward.
 */
final class ApplicationStateMachine {

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED_TRANSITIONS = Map.of(
            APPLIED, EnumSet.of(SCREENED, REJECTED, WITHDRAWN),
            SCREENED, EnumSet.of(INTERVIEWING, REJECTED, WITHDRAWN),
            INTERVIEWING, EnumSet.of(VERIFICATION, OFFER, REJECTED, WITHDRAWN),
            VERIFICATION, EnumSet.of(OFFER, REJECTED, WITHDRAWN),
            OFFER, EnumSet.of(HIRED, REJECTED, WITHDRAWN),
            HIRED, EnumSet.noneOf(ApplicationStatus.class),
            REJECTED, EnumSet.noneOf(ApplicationStatus.class),
            WITHDRAWN, EnumSet.noneOf(ApplicationStatus.class));

    private ApplicationStateMachine() {
    }

    static void validateTransition(ApplicationStatus from, ApplicationStatus to) {
        if (from == to) {
            throw new BadRequestException("Application is already " + to);
        }
        if (!ALLOWED_TRANSITIONS.get(from).contains(to)) {
            throw new BadRequestException("Cannot move an application from " + from + " to " + to);
        }
    }
}
