package com.nearjobs.application.domain;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Lifecycle state of an application. Mirrors the {@code application_status}
 * Postgres enum. The transition graph below is the canonical source of truth
 * — services consult {@link #canTransitionTo(ApplicationStatus)} before
 * mutating state, so no controller can corrupt the workflow by accident.
 *
 * <pre>
 *   SUBMITTED ──► VIEWED ──► SHORTLISTED ──► INTERVIEW_SCHEDULED ──► HIRED
 *       │           │              │                │                  │
 *       └───────────┴──────────────┴────────────────┴──────────────►  REJECTED
 *       │
 *       └──► WITHDRAWN  (jobseeker-initiated; allowed from any non-terminal state)
 * </pre>
 */
public enum ApplicationStatus {
    SUBMITTED,
    VIEWED,
    SHORTLISTED,
    INTERVIEW_SCHEDULED,
    REJECTED,
    HIRED,
    WITHDRAWN;

    private static final Map<ApplicationStatus, Set<ApplicationStatus>> ALLOWED = Map.of(
            SUBMITTED,           EnumSet.of(VIEWED, SHORTLISTED, REJECTED, WITHDRAWN),
            VIEWED,              EnumSet.of(SHORTLISTED, REJECTED, WITHDRAWN),
            SHORTLISTED,         EnumSet.of(INTERVIEW_SCHEDULED, REJECTED, HIRED, WITHDRAWN),
            INTERVIEW_SCHEDULED, EnumSet.of(HIRED, REJECTED, WITHDRAWN),
            REJECTED,            EnumSet.noneOf(ApplicationStatus.class),
            HIRED,               EnumSet.noneOf(ApplicationStatus.class),
            WITHDRAWN,           EnumSet.noneOf(ApplicationStatus.class)
    );

    public boolean canTransitionTo(final ApplicationStatus target) {
        return ALLOWED.getOrDefault(this, EnumSet.noneOf(ApplicationStatus.class)).contains(target);
    }

    public boolean isTerminal() {
        return this == REJECTED || this == HIRED || this == WITHDRAWN;
    }
}
