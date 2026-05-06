package com.nearjobs.auth.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @Pattern(regexp = "^\\+?[1-9]\\d{7,14}$")
        String phone,

        @Email
        String email,

        @NotBlank
        String password
) {
    @AssertTrue(message = "either phone or email is required")
    public boolean hasTarget() {
        return (phone != null && !phone.isBlank()) || (email != null && !email.isBlank());
    }
}
