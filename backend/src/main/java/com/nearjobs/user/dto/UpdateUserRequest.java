package com.nearjobs.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Size(max = 120) String fullName,
        @Email           String email,
        @Size(max = 10)  String locale
) {}
