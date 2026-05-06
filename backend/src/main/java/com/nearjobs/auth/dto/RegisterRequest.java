package com.nearjobs.auth.dto;

import com.nearjobs.user.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "^\\+?[1-9]\\d{7,14}$")
        String phone,

        @Email
        String email,

        @NotBlank @Size(max = 120)
        String fullName,

        @NotNull
        UserRole role,

        @Size(min = 8, max = 128)
        String password
) {}
