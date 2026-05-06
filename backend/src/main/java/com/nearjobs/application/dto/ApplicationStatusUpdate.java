package com.nearjobs.application.dto;

import com.nearjobs.application.domain.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ApplicationStatusUpdate(
        @NotNull          ApplicationStatus status,
        @Size(max = 2000) String notes
) {}
