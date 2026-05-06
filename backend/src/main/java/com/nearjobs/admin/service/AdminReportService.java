package com.nearjobs.admin.service;

import com.nearjobs.admin.domain.Report;
import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.domain.ReportTarget;
import com.nearjobs.admin.dto.ReportRequest;
import com.nearjobs.admin.dto.ReportResolution;
import com.nearjobs.admin.dto.ReportResponse;
import com.nearjobs.admin.repository.ReportRepository;
import com.nearjobs.common.audit.AuditService;
import com.nearjobs.common.exception.ConflictException;
import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.common.security.CurrentUser;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Reports flow.
 *
 * <p>Submission ({@link #submit(ReportRequest)}) is open to any authenticated
 * user. Listing and resolution are admin-only and live in this service so
 * the controller layer can treat them uniformly.
 */
@Service
public class AdminReportService {

    private final ReportRepository reports;
    private final UserRepository users;
    private final AuditService audit;
    private final CurrentUser currentUser;

    public AdminReportService(final ReportRepository reports,
                              final UserRepository users,
                              final AuditService audit,
                              final CurrentUser currentUser) {
        this.reports = reports;
        this.users = users;
        this.audit = audit;
        this.currentUser = currentUser;
    }

    /** End-user submission. Returns the created report. */
    @Transactional
    public ReportResponse submit(final ReportRequest req) {
        final UUID userId = currentUser.requireId();
        final User reporter = users.findById(userId)
                .orElseThrow(() -> new NotFoundException("Reporter not found"));

        final Report r = new Report();
        r.setReporter(reporter);
        r.setTargetType(req.targetType());
        r.setTargetId(req.targetId());
        r.setReason(req.reason());
        r.setDetails(req.details() == null ? null : req.details().trim());
        r.setStatus(ReportStatus.OPEN);

        final Report saved = reports.save(r);
        return ReportResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public Page<ReportResponse> list(final ReportStatus statusFilter,
                                     final ReportTarget targetType,
                                     final UUID targetId,
                                     final int page, final int size) {
        final Pageable pageable = PageRequest.of(Math.max(0, page),
                Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        if (targetType != null && targetId != null) {
            return reports.findByTargetTypeAndTargetId(targetType, targetId, pageable)
                    .map(ReportResponse::from);
        }
        if (statusFilter != null) {
            return reports.findByStatus(statusFilter, pageable).map(ReportResponse::from);
        }
        return reports.findAll(pageable).map(ReportResponse::from);
    }

    @Transactional(readOnly = true)
    public ReportResponse byId(final UUID id) {
        return reports.findById(id).map(ReportResponse::from)
                .orElseThrow(() -> new NotFoundException("Report not found"));
    }

    @Transactional
    public ReportResponse resolve(final UUID id, final ReportResolution resolution) {
        final Report r = reports.findById(id)
                .orElseThrow(() -> new NotFoundException("Report not found"));
        if (r.getStatus().isTerminal()) {
            throw new ConflictException("Report is already " + r.getStatus().name());
        }
        final UUID adminId = currentUser.requireId();
        final User admin = users.findById(adminId).orElseThrow(() -> new NotFoundException("Admin not found"));
        r.resolve(admin, resolution.adminNotes(), resolution.dismiss());
        final Report saved = reports.save(r);

        audit.record(resolution.dismiss() ? "admin.report.dismiss" : "admin.report.resolve",
                "report", saved.getId(),
                Map.of("targetType", r.getTargetType().name(),
                       "targetId",   String.valueOf(r.getTargetId()),
                       "notes",      resolution.adminNotes() == null ? "" : resolution.adminNotes()));
        return ReportResponse.from(saved);
    }

    /** Promote an OPEN report into REVIEWING — useful as a "claimed" signal in a multi-admin queue. */
    @Transactional
    public ReportResponse claim(final UUID id) {
        final Report r = reports.findById(id)
                .orElseThrow(() -> new NotFoundException("Report not found"));
        if (r.getStatus() != ReportStatus.OPEN) {
            throw new ConflictException("Only OPEN reports can be claimed");
        }
        r.setStatus(ReportStatus.REVIEWING);
        final Report saved = reports.save(r);
        audit.record("admin.report.claim", "report", saved.getId(),
                Map.of("targetType", r.getTargetType().name()));
        return ReportResponse.from(saved);
    }
}
