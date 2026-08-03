package com.gurukul.hiring.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.hiring.entity.RequisitionStatus;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static com.gurukul.hiring.entity.RequisitionStatus.CLOSED;
import static com.gurukul.hiring.entity.RequisitionStatus.DRAFT;
import static com.gurukul.hiring.entity.RequisitionStatus.FILLED;
import static com.gurukul.hiring.entity.RequisitionStatus.ON_HOLD;
import static com.gurukul.hiring.entity.RequisitionStatus.PENDING_APPROVAL;
import static com.gurukul.hiring.entity.RequisitionStatus.PUBLISHED;

/**
 * Before this class existed, {@code RequisitionStatus} could be set to any
 * value from any other with no validation at all — {@code PENDING_APPROVAL},
 * {@code ON_HOLD}, {@code CLOSED} and {@code FILLED} were enum values with no
 * code path that ever set them. This is a first-pass transition table, not
 * sourced from any spec (no PRD or information-architecture spec was
 * available when it was written).
 */
final class RequisitionStateMachine {

    private static final Map<RequisitionStatus, Set<RequisitionStatus>> ALLOWED_TRANSITIONS = Map.of(
            DRAFT, EnumSet.of(PENDING_APPROVAL, PUBLISHED),
            PENDING_APPROVAL, EnumSet.of(PUBLISHED, DRAFT),
            PUBLISHED, EnumSet.of(ON_HOLD, CLOSED, FILLED),
            ON_HOLD, EnumSet.of(PUBLISHED, CLOSED),
            CLOSED, EnumSet.noneOf(RequisitionStatus.class),
            FILLED, EnumSet.noneOf(RequisitionStatus.class));

    private RequisitionStateMachine() {
    }

    static void validateTransition(RequisitionStatus from, RequisitionStatus to) {
        if (from == to) {
            throw new BadRequestException("Requisition is already " + to);
        }
        if (!ALLOWED_TRANSITIONS.get(from).contains(to)) {
            throw new BadRequestException("Cannot move a requisition from " + from + " to " + to);
        }
    }
}
