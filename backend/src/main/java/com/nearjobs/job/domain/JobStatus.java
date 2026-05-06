package com.nearjobs.job.domain;

import java.util.EnumSet;
import java.util.Set;

/** Lifecycle state of a posted job. Mirrors the {@code job_status} Postgres enum. */
public enum JobStatus {
    /** Saved by the employer, not yet submitted for review. */
    DRAFT,
    /** Submitted; awaiting admin moderation.                */
    PENDING_REVIEW,
    /** Visible to jobseekers; accepting applications.        */
    ACTIVE,
    /** Temporarily hidden by the employer.                   */
    PAUSED,
    /** No longer accepting applications.                     */
    CLOSED,
    /** Rejected by an admin.                                 */
    REJECTED;

    private static final Set<JobStatus> SEARCHABLE = EnumSet.of(ACTIVE);

    public boolean isSearchable()    { return SEARCHABLE.contains(this); }
    public boolean isEditableByOwner() { return this == DRAFT || this == PENDING_REVIEW || this == PAUSED; }
}
