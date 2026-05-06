package com.nearjobs.job.web;

import com.nearjobs.common.web.ApiResponse;
import com.nearjobs.common.web.PageResponse;
import com.nearjobs.job.dto.SavedJobResponse;
import com.nearjobs.job.service.SavedJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("${nearjobs.api.base-path}/jobseekers/me/saved-jobs")
@Tag(name = "Saved jobs", description = "Bookmarked jobs for the calling jobseeker.")
@SecurityRequirement(name = "bearerAuth")
@PreAuthorize("hasRole('JOBSEEKER')")
public class SavedJobController {

    private final SavedJobService savedJobs;

    public SavedJobController(final SavedJobService savedJobs) {
        this.savedJobs = savedJobs;
    }

    @GetMapping
    @Operation(summary = "List the caller's saved jobs (paged, newest first).")
    public PageResponse<SavedJobResponse> list(
            @RequestParam(defaultValue = "0")  final int page,
            @RequestParam(defaultValue = "20") final int size) {
        return PageResponse.of(savedJobs.list(page, size));
    }

    @PostMapping("/{jobId}")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Bookmark an ACTIVE job. Returns 409 if it's already saved.")
    public SavedJobResponse save(@PathVariable final UUID jobId) {
        return savedJobs.save(jobId);
    }

    @DeleteMapping("/{jobId}")
    @Operation(summary = "Remove a bookmark. Returns 404 if it wasn't saved.")
    public ApiResponse<Void> unsave(@PathVariable final UUID jobId) {
        savedJobs.unsave(jobId);
        return ApiResponse.message("Removed");
    }
}
