package com.nearjobs.admin.dto;

import com.nearjobs.admin.domain.ReportReason;
import com.nearjobs.admin.domain.ReportTarget;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ReportRequest(
        @NotNull          ReportTarget targetType,
        @NotNull          UUID         targetId,
        @NotNull          ReportReason reason,
        @Size(max = 5000) String       details
) {}
