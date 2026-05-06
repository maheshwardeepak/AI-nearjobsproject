package com.nearjobs.admin.dto;

import jakarta.validation.constraints.Size;

public record ReportResolution(
        boolean           dismiss,
        @Size(max = 2000) String adminNotes
) {}
