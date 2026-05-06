package com.nearjobs.application.domain;

import org.junit.jupiter.api.Test;

import static com.nearjobs.application.domain.ApplicationStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure-Java unit tests for the application-status state machine. These run
 * without Spring/Postgres so they execute in milliseconds and act as a tight
 * regression net for the workflow.
 */
class ApplicationStatusTest {

    @Test
    void terminalStatesCannotTransition() {
        for (final ApplicationStatus terminal : new ApplicationStatus[]{REJECTED, HIRED, WITHDRAWN}) {
            for (final ApplicationStatus other : ApplicationStatus.values()) {
                assertThat(terminal.canTransitionTo(other))
                        .as("terminal %s -> %s", terminal, other)
                        .isFalse();
            }
            assertThat(terminal.isTerminal()).isTrue();
        }
    }

    @Test
    void submittedAllowsExpectedNextStates() {
        assertThat(SUBMITTED.canTransitionTo(VIEWED)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(SHORTLISTED)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(REJECTED)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(WITHDRAWN)).isTrue();
        assertThat(SUBMITTED.canTransitionTo(HIRED)).isFalse();
        assertThat(SUBMITTED.canTransitionTo(INTERVIEW_SCHEDULED)).isFalse();
    }

    @Test
    void shortlistedToHiredViaInterviewIsAllowed() {
        assertThat(SHORTLISTED.canTransitionTo(INTERVIEW_SCHEDULED)).isTrue();
        assertThat(INTERVIEW_SCHEDULED.canTransitionTo(HIRED)).isTrue();
    }

    @Test
    void noSelfTransitions() {
        for (final ApplicationStatus s : ApplicationStatus.values()) {
            assertThat(s.canTransitionTo(s)).as("self-transition %s", s).isFalse();
        }
    }
}
