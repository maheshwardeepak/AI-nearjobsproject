package com.nearjobs.job.domain;

/** Salary normalisation period. Mirrors the {@code salary_period} Postgres enum. */
public enum SalaryPeriod {
    HOURLY,
    DAILY,
    MONTHLY,
    YEARLY
}
