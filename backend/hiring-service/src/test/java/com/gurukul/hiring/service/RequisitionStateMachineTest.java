package com.gurukul.hiring.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.hiring.entity.RequisitionStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static com.gurukul.hiring.entity.RequisitionStatus.CLOSED;
import static com.gurukul.hiring.entity.RequisitionStatus.DRAFT;
import static com.gurukul.hiring.entity.RequisitionStatus.FILLED;
import static com.gurukul.hiring.entity.RequisitionStatus.ON_HOLD;
import static com.gurukul.hiring.entity.RequisitionStatus.PENDING_APPROVAL;
import static com.gurukul.hiring.entity.RequisitionStatus.PUBLISHED;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequisitionStateMachineTest {

    @ParameterizedTest
    @CsvSource({
            "DRAFT, PENDING_APPROVAL",
            "DRAFT, PUBLISHED",
            "PENDING_APPROVAL, PUBLISHED",
            "PENDING_APPROVAL, DRAFT",
            "PUBLISHED, ON_HOLD",
            "PUBLISHED, CLOSED",
            "PUBLISHED, FILLED",
            "ON_HOLD, PUBLISHED",
            "ON_HOLD, CLOSED",
    })
    void allowsEveryLegalTransition(RequisitionStatus from, RequisitionStatus to) {
        assertThatCode(() -> RequisitionStateMachine.validateTransition(from, to)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "DRAFT, ON_HOLD",
            "DRAFT, CLOSED",
            "DRAFT, FILLED",
            "PUBLISHED, DRAFT",
            "PUBLISHED, PENDING_APPROVAL",
            "CLOSED, PUBLISHED",
            "CLOSED, DRAFT",
            "FILLED, PUBLISHED",
            "ON_HOLD, DRAFT",
            "ON_HOLD, FILLED",
    })
    void rejectsEveryIllegalTransition(RequisitionStatus from, RequisitionStatus to) {
        assertThatThrownBy(() -> RequisitionStateMachine.validateTransition(from, to))
                .isInstanceOf(BadRequestException.class);
    }

    @ParameterizedTest
    @CsvSource({"DRAFT", "PENDING_APPROVAL", "PUBLISHED", "ON_HOLD", "CLOSED", "FILLED"})
    void rejectsATransitionToTheSameStatus(RequisitionStatus status) {
        assertThatThrownBy(() -> RequisitionStateMachine.validateTransition(status, status))
                .isInstanceOf(BadRequestException.class);
    }

    @ParameterizedTest
    @CsvSource({"CLOSED", "FILLED"})
    void terminalStatusesAllowNoTransitionsAtAll(RequisitionStatus terminal) {
        for (RequisitionStatus target : RequisitionStatus.values()) {
            if (target == terminal) {
                continue;
            }
            assertThatThrownBy(() -> RequisitionStateMachine.validateTransition(terminal, target))
                    .isInstanceOf(BadRequestException.class);
        }
    }
}
