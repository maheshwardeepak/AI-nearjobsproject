package com.nearjobs.admin.web;

import com.nearjobs.admin.dto.EmployerVerificationDecision;
import com.nearjobs.admin.dto.JobModerationDecision;
import com.nearjobs.admin.service.AdminJobService;
import com.nearjobs.common.web.PageResponse;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.dto.JobResponse;
import com.nearjobs.user.dto.EmployerProfileResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/admin")
@Tag(name = "Admin · jobs & employers", description = "Moderate job postings, verify employers.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('ADMIN')")
public class AdminJobController {

    private final AdminJobService service;

    public AdminJobController(final AdminJobService service) { this.service = service; }

    @GetMapping("/jobs")
    @Operation(summary = "List jobs with optional status filter (default: PENDING_REVIEW first).")
    public PageResponse<JobResponse> list(
            @RequestParam(required = false) final JobStatus status,
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(service.list(status, page, size));
    }

    @PostMapping("/jobs/{id}/approve")
    @Operation(summary = "Approve a PENDING_REVIEW or DRAFT job (forces ACTIVE; honours 2-active rule).")
    public JobResponse approve(@PathVariable final UUID id,
                               @Valid @RequestBody(required = false) final JobModerationDecision body) {
        return service.approve(id, body);
    }

    @PostMapping("/jobs/{id}/reject")
    @Operation(summary = "Reject a job; moderation notes are stored on the entity.")
    public JobResponse reject(@PathVariable final UUID id,
                              @Valid @RequestBody(required = false) final JobModerationDecision body) {
        return service.reject(id, body);
    }

    @PostMapping("/jobs/{id}/close")
    @Operation(summary = "Force-close any job (admin override).")
    public JobResponse forceClose(@PathVariable final UUID id,
                                  @RequestParam(required = false) final String reason) {
        return service.forceClose(id, reason);
    }

    @PostMapping("/employers/{id}/verify")
    @Operation(summary = "Toggle the verified flag on an employer profile (lifts/applies 2-active rule).")
    public EmployerProfileResponse verifyEmployer(@PathVariable final UUID id,
                                                  @Valid @RequestBody final EmployerVerificationDecision body) {
        return service.setVerification(id, body);
    }
}
