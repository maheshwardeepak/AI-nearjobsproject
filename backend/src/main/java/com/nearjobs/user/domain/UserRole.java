package com.nearjobs.user.domain;

/** Top-level role of a NearJobs principal. Mirrors the {@code user_role} Postgres enum. */
public enum UserRole {
    JOBSEEKER,
    EMPLOYER,
    ADMIN;

    public boolean isAdmin()     { return this == ADMIN; }
    public boolean isEmployer()  { return this == EMPLOYER; }
    public boolean isJobseeker() { return this == JOBSEEKER; }
}
