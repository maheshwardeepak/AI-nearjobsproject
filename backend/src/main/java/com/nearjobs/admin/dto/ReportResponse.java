package com.nearjobs.admin.dto;

import com.nearjobs.admin.domain.Report;
import com.nearjobs.admin.domain.ReportReason;
import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.domain.ReportTarget;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReportResponse(
        UUID            id,
        UUID            reporterId,
        ReportTarget    targetType,
        UUID            targetId,
        ReportReason    reason,
        String          details,
        ReportStatus    status,
        String          adminNotes,
        UUID            resolvedById,
        OffsetDateTime  createdAt,
        OffsetDateTime  resolvedAt
) {
    public static ReportResponse from(final Report r) {
        return new ReportResponse(
                r.getId(),
                r.getReporter() == null ? null : r.getReporter().getId(),
                r.getTargetType(),
                r.getTargetId(),
                r.getReason(),
                r.getDetails(),
                r.getStatus(),
                r.getAdminNotes(),
                r.getResolvedBy() == null ? null : r.getResolvedBy().getId(),
                r.getCreatedAt(),
                r.getResolvedAt()
        );
    }
}
