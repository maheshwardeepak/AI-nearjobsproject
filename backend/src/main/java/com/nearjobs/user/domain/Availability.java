package com.nearjobs.user.domain;

/** When a jobseeker can start. Mirrors the {@code availability} Postgres enum. */
public enum Availability {
    IMMEDIATE,
    WITHIN_15_DAYS,
    WITHIN_30_DAYS,
    FLEXIBLE
}
