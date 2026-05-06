package com.nearjobs.application.web;

import com.nearjobs.application.domain.ApplicationStatus;
import com.nearjobs.application.dto.ApplicationRequest;
import com.nearjobs.application.dto.ApplicationResponse;
import com.nearjobs.application.dto.ApplicationStatusUpdate;
import com.nearjobs.application.service.ApplicationService;
import com.nearjobs.common.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Application endpoints. Routes are split by caller role:
 * <ul>
 *   <li>{@code POST /jobs/{id}/apply}, {@code GET /jobseekers/me/applications},
 *       {@code POST /applications/{id}/withdraw} — JOBSEEKER</li>
 *   <li>{@code GET /employers/me/applications}, {@code GET /jobs/{id}/applications},
 *       {@code POST /applications/{id}/status} — EMPLOYER</li>
 *   <li>{@code GET /applications/{id}} — either side, ownership-checked</li>
 * </ul>
 */
@RestController
@RequestMapping("${nearjobs.api.base-path}")
@Tag(name = "Applications", description = "Apply, withdraw, status updates, lists.")
@SecurityRequirement(name = "bearerAuth")
public class ApplicationController {

    private final ApplicationService applications;

    public ApplicationController(final ApplicationService applications) {
        this.applications = applications;
    }

    // ============== Jobseeker ==============
    @PostMapping("/jobs/{jobId}/apply")
    @PreAuthorize("hasRole('JOBSEEKER')")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Apply for a job. Returns 409 if you have already applied.")
    public ApplicationResponse apply(@PathVariable final UUID jobId,
                                     @Valid @RequestBody final ApplicationRequest req) {
        return applications.apply(jobId, req);
    }

    @GetMapping("/jobseekers/me/applications")
    @PreAuthorize("hasRole('JOBSEEKER')")
    @Operation(summary = "List the calling jobseeker's applications, optionally filtered by status.")
    public PageResponse<ApplicationResponse> myApplications(
            @RequestParam(required = false) final ApplicationStatus status,
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(applications.mine(status, page, size));
    }

    @PostMapping("/applications/{id}/withdraw")
    @PreAuthorize("hasRole('JOBSEEKER')")
    @Operation(summary = "Withdraw the calling jobseeker's application.")
    public ApplicationResponse withdraw(@PathVariable final UUID id) {
        return applications.withdraw(id);
    }

    // ============== Employer ==============
    @GetMapping("/employers/me/applications")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "List all applications across the calling employer's jobs.")
    public PageResponse<ApplicationResponse> employerInbox(
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(applications.forEmployer(page, size));
    }

    @GetMapping("/jobs/{jobId}/applications")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "List applications for one of the calling employer's jobs.")
    public PageResponse<ApplicationResponse> byJob(
            @PathVariable final UUID jobId,
            @RequestParam(required = false) final ApplicationStatus status,
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(applications.byJob(jobId, status, page, size));
    }

    @PostMapping("/applications/{id}/status")
    @PreAuthorize("hasRole('EMPLOYER')")
    @Operation(summary = "Move an application along the funnel; transitions are state-machine guarded.")
    public ApplicationResponse updateStatus(@PathVariable final UUID id,
                                            @Valid @RequestBody final ApplicationStatusUpdate req) {
        return applications.updateStatus(id, req);
    }

    // ============== Either ==============
    @GetMapping("/applications/{id}")
    @Operation(summary = "Read a single application. Auto-flips SUBMITTED→VIEWED for the employer.")
    public ApplicationResponse byId(@PathVariable final UUID id) {
        return applications.byId(id);
    }
}
