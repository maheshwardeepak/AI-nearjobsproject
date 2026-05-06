package com.nearjobs.admin.dto;

import jakarta.validation.constraints.Size;

/** Body of {@code POST /admin/employers/{id}/verify}. */
public record EmployerVerificationDecision(
        boolean           verified,
        @Size(max = 2000) String notes
) {}
