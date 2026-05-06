package com.nearjobs.job.domain;

/** Engagement type of a posted job. Mirrors the {@code job_type} Postgres enum. */
public enum JobType {
    FULL_TIME,
    PART_TIME,
    CONTRACT,
    INTERNSHIP,
    GIG,
    FREELANCE
}
