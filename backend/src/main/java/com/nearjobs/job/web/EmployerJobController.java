package com.nearjobs.job.web;

import com.nearjobs.common.web.PageResponse;
import com.nearjobs.job.domain.JobStatus;
import com.nearjobs.job.dto.JobRequest;
import com.nearjobs.job.dto.JobResponse;
import com.nearjobs.job.service.JobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/** Employer-owned job CRUD + lifecycle endpoints. All routes require the EMPLOYER role. */
@RestController
@RequestMapping("${nearjobs.api.base-path}")
@Tag(name = "Employer jobs", description = "Create / edit / publish / pause / close jobs.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('EMPLOYER')")
public class EmployerJobController {

    private final JobService jobs;

    public EmployerJobController(final JobService jobs) { this.jobs = jobs; }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new job in DRAFT status.")
    public JobResponse create(@Valid @RequestBody final JobRequest req) {
        return jobs.create(req);
    }

    @PutMapping("/jobs/{id}")
    @Operation(summary = "Update a DRAFT / PENDING_REVIEW / PAUSED job.")
    public JobResponse update(@PathVariable final UUID id,
                              @Valid @RequestBody final JobRequest req) {
        return jobs.update(id, req);
    }

    @PostMapping("/jobs/{id}/publish")
    @Operation(summary = "Publish a job. Verified employer → ACTIVE; otherwise → PENDING_REVIEW.")
    public JobResponse publish(@PathVariable final UUID id) {
        return jobs.publish(id);
    }

    @PostMapping("/jobs/{id}/pause")
    @Operation(summary = "Pause an ACTIVE job (becomes PAUSED).")
    public JobResponse pause(@PathVariable final UUID id) {
        return jobs.pause(id);
    }

    @PostMapping("/jobs/{id}/resume")
    @Operation(summary = "Resume a PAUSED job (re-checks the 2-active rule for unverified employers).")
    public JobResponse resume(@PathVariable final UUID id) {
        return jobs.resume(id);
    }

    @PostMapping("/jobs/{id}/close")
    @Operation(summary = "Close a job permanently.")
    public JobResponse close(@PathVariable final UUID id) {
        return jobs.close(id);
    }

    @GetMapping("/employers/me/jobs")
    @Operation(summary = "List the calling employer's jobs (any status, paged).")
    public PageResponse<JobResponse> myJobs(
            @RequestParam(value = "status", required = false) final JobStatus status,
            @RequestParam(value = "page",   defaultValue = "0")  final int page,
            @RequestParam(value = "size",   defaultValue = "20") final int size) {
        final Page<JobResponse> p = jobs.myJobs(status, page, size);
        return PageResponse.of(p);
    }
}
