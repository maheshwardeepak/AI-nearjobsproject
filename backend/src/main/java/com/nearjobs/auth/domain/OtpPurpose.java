package com.nearjobs.auth.domain;

/** Purpose for an issued OTP code. Mirrors the {@code otp_purpose} Postgres enum. */
public enum OtpPurpose {
    LOGIN,
    REGISTER,
    RESET_PASSWORD,
    VERIFY_EMAIL,
    VERIFY_PHONE
}
