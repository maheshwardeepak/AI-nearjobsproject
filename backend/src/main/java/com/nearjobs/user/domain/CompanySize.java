package com.nearjobs.user.domain;

/** Coarse company-size buckets. Mirrors the {@code company_size} Postgres enum. */
public enum CompanySize {
    /** 1 person.        */ SOLO,
    /** 2-10 people.     */ SMALL,
    /** 11-50 people.    */ MEDIUM,
    /** 51-500 people.   */ LARGE,
    /** 500+ people.     */ ENTERPRISE
}
