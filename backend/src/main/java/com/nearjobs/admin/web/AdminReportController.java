package com.nearjobs.admin.web;

import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.domain.ReportTarget;
import com.nearjobs.admin.dto.ReportResolution;
import com.nearjobs.admin.dto.ReportResponse;
import com.nearjobs.admin.service.AdminReportService;
import com.nearjobs.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/admin/reports")
@Tag(name = "Admin · reports", description = "List and resolve user-submitted reports.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminReportController {

    private final AdminReportService service;

    public AdminReportController(final AdminReportService service) { this.service = service; }

    @GetMapping
    @Operation(summary = "List reports with optional status / target filters.")
    public PageResponse<ReportResponse> list(
            @RequestParam(required = false) final ReportStatus status,
            @RequestParam(required = false) final ReportTarget targetType,
            @RequestParam(required = false) final UUID         targetId,
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(service.list(status, targetType, targetId, page, size));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Fetch a single report.")
    public ReportResponse byId(@PathVariable final UUID id) {
        return service.byId(id);
    }

    @PostMapping("/{id}/claim")
    @Operation(summary = "Move OPEN -> REVIEWING (admin claims the queue item).")
    public ReportResponse claim(@PathVariable final UUID id) {
        return service.claim(id);
    }

    @PostMapping("/{id}/resolve")
    @Operation(summary = "Resolve or dismiss a report; admin notes recorded on the entity and audit log.")
    public ReportResponse resolve(@PathVariable final UUID id,
                                  @Valid @RequestBody final ReportResolution body) {
        return service.resolve(id, body);
    }
}
