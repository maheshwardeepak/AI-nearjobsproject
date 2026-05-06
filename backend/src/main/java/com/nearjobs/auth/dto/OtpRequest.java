package com.nearjobs.auth.dto;

import com.nearjobs.auth.domain.OtpPurpose;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Payload for {@code POST /auth/otp/request}. Either {@code phone} or
 * {@code email} must be supplied; the {@link #hasTarget()} cross-field
 * validator enforces it at the framework level.
 */
public record OtpRequest(
        @Pattern(regexp = "^\\+?[1-9]\\d{7,14}$", message = "phone must be a valid E.164 number")
        String phone,

        @Email
        String email,

        @NotNull
        OtpPurpose purpose
) {
    @AssertTrue(message = "either phone or email is required")
    public boolean hasTarget() {
        return (phone != null && !phone.isBlank()) || (email != null && !email.isBlank());
    }
}
