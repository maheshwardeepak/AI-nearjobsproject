package com.nearjobs.admin.web;

import com.nearjobs.admin.dto.ReportRequest;
import com.nearjobs.admin.dto.ReportResponse;
import com.nearjobs.admin.service.AdminReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * End-user report submission. Open to any authenticated user (jobseeker,
 * employer, admin). Resolution lives in {@link AdminReportController}.
 */
@RestController
@RequestMapping("${nearjobs.api.base-path}/reports")
@Tag(name = "Reports", description = "Submit a moderation report.")
@SecurityRequirement(name = "bearerAuth")
public class ReportSubmissionController {

    private final AdminReportService service;

    public ReportSubmissionController(final AdminReportService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a report against a job, user, or application.")
    public ReportResponse submit(@Valid @RequestBody final ReportRequest req) {
        return service.submit(req);
    }
}
