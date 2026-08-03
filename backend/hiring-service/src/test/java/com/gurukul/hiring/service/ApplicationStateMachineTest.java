package com.gurukul.hiring.service;

import com.gurukul.common.exception.BadRequestException;
import com.gurukul.hiring.entity.ApplicationStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApplicationStateMachineTest {

    @ParameterizedTest
    @CsvSource({
            "APPLIED, SCREENED",
            "APPLIED, REJECTED",
            "APPLIED, WITHDRAWN",
            "SCREENED, INTERVIEWING",
            "SCREENED, REJECTED",
            "SCREENED, WITHDRAWN",
            "INTERVIEWING, VERIFICATION",
            "INTERVIEWING, OFFER",
            "INTERVIEWING, REJECTED",
            "INTERVIEWING, WITHDRAWN",
            "VERIFICATION, OFFER",
            "VERIFICATION, REJECTED",
            "VERIFICATION, WITHDRAWN",
            "OFFER, HIRED",
            "OFFER, REJECTED",
            "OFFER, WITHDRAWN",
    })
    void allowsEveryLegalTransition(ApplicationStatus from, ApplicationStatus to) {
        assertThatCode(() -> ApplicationStateMachine.validateTransition(from, to)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @CsvSource({
            "APPLIED, INTERVIEWING",
            "APPLIED, HIRED",
            "SCREENED, OFFER",
            "SCREENED, HIRED",
            "INTERVIEWING, HIRED",
            "VERIFICATION, HIRED",
            "VERIFICATION, SCREENED",
            "OFFER, SCREENED",
            "OFFER, VERIFICATION",
    })
    void rejectsEveryIllegalForwardSkipOrBackwardTransition(ApplicationStatus from, ApplicationStatus to) {
        assertThatThrownBy(() -> ApplicationStateMachine.validateTransition(from, to))
                .isInstanceOf(BadRequestException.class);
    }

    @ParameterizedTest
    @CsvSource({"HIRED", "REJECTED", "WITHDRAWN"})
    void terminalStatusesAllowNoTransitionsAtAll(ApplicationStatus terminal) {
        for (ApplicationStatus target : ApplicationStatus.values()) {
            if (target == terminal) {
                continue;
            }
            assertThatThrownBy(() -> ApplicationStateMachine.validateTransition(terminal, target))
                    .isInstanceOf(BadRequestException.class);
        }
    }

    @ParameterizedTest
    @CsvSource({"APPLIED", "SCREENED", "INTERVIEWING", "VERIFICATION", "OFFER", "HIRED", "REJECTED", "WITHDRAWN"})
    void rejectsATransitionToTheSameStatus(ApplicationStatus status) {
        assertThatThrownBy(() -> ApplicationStateMachine.validateTransition(status, status))
                .isInstanceOf(BadRequestException.class);
    }
}
