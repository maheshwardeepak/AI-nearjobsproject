package com.nearjobs.job.domain;

/** Where the work is performed. Mirrors the {@code work_mode} Postgres enum. */
public enum WorkMode {
    ONSITE,
    REMOTE,
    HYBRID
}
