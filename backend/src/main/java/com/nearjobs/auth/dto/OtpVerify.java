package com.nearjobs.auth.dto;

import com.nearjobs.auth.domain.OtpPurpose;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Payload for {@code POST /auth/otp/verify}. */
public record OtpVerify(
        @Pattern(regexp = "^\\+?[1-9]\\d{7,14}$")
        String phone,

        @Email
        String email,

        @NotBlank @Size(min = 4, max = 8)
        String code,

        @NotNull
        OtpPurpose purpose
) {
    @AssertTrue(message = "either phone or email is required")
    public boolean hasTarget() {
        return (phone != null && !phone.isBlank()) || (email != null && !email.isBlank());
    }
}
